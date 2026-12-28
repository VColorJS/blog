---
title: "Redis 缓存实战：从数据结构选型到 Spring Boot 生产落地"
slug: "redis-caching-in-practice"
excerpt: "结合高并发业务实践，系统梳理 Redis 数据结构选型、缓存穿透/击穿/雪崩防护、分布式锁正确姿势、持久化与集群架构，以及 Spring Boot 3 集成代码示例与生产避坑指南。"
status: "PUBLISHED"
draft: false
categories:
  - "后端中间件"
tags:
  - "Redis"
  - "缓存"
  - "分布式锁"
  - "Spring Boot"
---

## 适用场景

在典型的互联网后端架构中，关系型数据库（如 MySQL）的磁盘 I/O 与锁竞争往往是系统的第一道瓶颈。Redis 基于内存存储与高效事件循环模型，单节点即可轻松提供数万到十万级 QPS 与亚毫秒级响应延迟，主要适用于以下场景：

- **热点数据缓存**：商品详情、用户信息、配置字典、首页聚合数据等读多写少场景，大幅降低数据库读压力。
- **高并发计数与限流**：文章阅读量、点赞数、秒杀库存预扣减、基于滑动窗口或令牌桶的接口限流。
- **分布式协调与会话共享**：分布式会话（Session）、幂等去重 Token、基于 Lua 与 Redisson 的分布式互斥锁。
- **排行榜与社交关系**：实时积分榜（ZSet）、共同关注/好友推荐（Set）、用户签到与活跃统计（Bitmap / HyperLogLog）。

> **何时不该用 Redis**：需要强 ACID 跨行事务、复杂多表关联查询、海量冷数据持久化存储的场景，应优先交给关系型数据库或列存/对象存储。

---

## 核心原理

理解 Redis 为什么快，以及它在高并发下的行为边界，是正确使用它的前提：

1. **纯内存操作与紧凑数据结构**：数据驻留内存，避免了磁盘寻道；底层针对小对象采用紧凑编码（如 `listpack`、`intset`、`embstr`），既省内存又提升 CPU 缓存命中率。
2. **单线程命令执行 + I/O 多路复用**：Redis 的核心命令执行始终在主线程串行完成，天然避免了多线程锁竞争与上下文切换开销；网络层借助 `epoll` / `kqueue` 同时监听数万连接。Redis 6.0 起引入多线程仅用于**网络数据读写与协议解析**，命令执行依然保持单线程原子性。
3. **过期删除与内存淘汰分离**：
   - **过期键删除**：采用「惰性删除（访问时检查）+ 定期抽样删除」组合策略，避免集中扫描阻塞主线程。
   - **内存淘汰（Eviction）**：当内存达到 `maxmemory` 上限时，依据 `maxmemory-policy` 淘汰数据，生产缓存实例通常推荐 `allkeys-lru` 或 `allkeys-lfu`（避免写满后直接返回 OOM 错误）。

---

## 数据结构选型指南

选错数据结构不仅浪费内存，还容易埋下慢查询隐患。生产选型可参考下表：

| 数据结构 | 典型业务场景 | 关键命令 | 底层编码（Redis 7.x） | 注意事项 |
| :--- | :--- | :--- | :--- | :--- |
| **String** | 对象 JSON 缓存、分布式锁、计数器 | `GET` / `SET` / `INCRBY` / `SET NX PX` | `int`、`embstr`（≤44B）、`raw` | 单个 value 不建议超过 10KB，避免大对象序列化与网络阻塞 |
| **Hash** | 用户资料、购物车、配置项 | `HGET` / `HSET` / `HINCRBY` / `HMGET` | `listpack`、`hashtable` | 支持按字段部分读写，但无法给单个 field 设置独立过期（Redis 7.4+ 引入 `HEXPIRE`） |
| **List** | 轻量级任务队列、最新动态流 | `LPUSH` / `RPOP` / `BRPOP` / `LRANGE` | `listpack`、`quicklist` | 慎用 `LRANGE key 0 -1` 拉取超长列表 |
| **Set** | 标签集合、抽奖去重、共同好友 | `SADD` / `SISMEMBER` / `SINTER` | `intset`、`listpack`、`hashtable` | 避免对百万级大 Set 执行 `SMEMBERS` 或在线 `SINTER` |
| **ZSet** | 排行榜、延迟任务队列、时间线 | `ZADD` / `ZRANGE` / `ZREVRANK` | `listpack`、`skiplist + dict` | 跳表支持 `O(log N)` 范围查询，需控制单 Key 元素量 |
| **Bitmap** | 连续签到、布隆过滤器、在线状态 | `SETBIT` / `GETBIT` / `BITCOUNT` | 基于 String 按位操作 | 避免把极大 offset（如用户 ID `10^9`）直接塞进单个 Bitmap 造成百 MB 大 Key |
| **HyperLogLog** | UV 独立访客去重统计 | `PFADD` / `PFCOUNT` | 固定约 12KB 稀疏/稠密结构 | 标准误差约 0.81%，不可还原明细元素 |
| **Stream** | 轻量消息队列、多消费组事件流 | `XADD` / `XREADGROUP` / `XACK` | `listpack` + Radix Tree | 务必配合 `MAXLEN ~` 裁剪历史消息防止内存无限增长 |

---

## 缓存穿透、击穿与雪崩防护

这三个问题本质上都是**请求绕过或击穿缓存层，直接把数据库打垮**，但成因与治理手段完全不同：

### 1. 缓存穿透（查不存在的数据）

- **成因**：恶意攻击或业务异常频繁查询根本不存在的 ID（如 `id = -1`），缓存和数据库均无记录，每次请求都直击 DB。
- **防护方案**：
  1. **参数合法性校验**：在网关或 Controller 层拦截明显非法 ID。
  2. **缓存空值（Null Value）**：DB 查询为空时在 Redis 写入短 TTL 占位值（如 `30s~60s`），同时配合随机抖动。
  3. **布隆过滤器（Bloom Filter）**：将全量有效 Key 预热到布隆过滤器（如 Redisson `RBloomFilter` 或 RedisBloom 模块），不存在则直接拒绝。注意布隆过滤器存在极低误判率且不支持直接删除元素。

### 2. 缓存击穿（单个热点 Key 突然失效）

- **成因**：某个超高并发访问的热点 Key（如爆款商品详情）过期瞬间，成百上千个并发请求同时发现缓存未命中，集体回源查询数据库。
- **防护方案**：
  1. **分布式互斥锁重建**：只放行一个线程获取锁后回源查库并重建缓存，其余线程短暂休眠后重试读取缓存；回源前须执行**双重检查（Double Check）**。
  2. **逻辑过期（永不过期 + 异步刷新）**：缓存物理上不设 TTL，而是在 Value 中记录 `expireAt` 时间戳；读到逻辑过期数据时，先返回旧值保证低延迟，同时通过互斥锁触发单个后台线程异步刷新。

### 3. 缓存雪崩（大面积 Key 同时失效或 Redis 宕机）

- **成因**：批量预热数据时设置了相同 TTL 导致同一秒大面积过期；或 Redis 集群整体故障不可用。
- **防护方案**：
  1. **TTL 随机打散**：基础过期时间叠加随机偏移量（如 `30 min + random(0, 300s)`）。
  2. **高可用集群**：采用 Sentinel 或 Redis Cluster 消除单点故障。
  3. **多级缓存 + 熔断降级**：在应用本地叠加 Caffeine 本地缓存承载极热数据，并通过 Resilience4j / Sentinel 对数据库回源做限流与降级兜底。

---

## 分布式锁的正确姿势

用 Redis 实现分布式锁时，新手最容易踩两个坑：**加锁与设过期不原子导致死锁**、**业务超时后误删别人持有的锁**。

### 1. 基础原子加锁与 Lua 安全解锁

加锁必须使用单条 `SET resource_name lock_value NX PX 30000` 命令，确保互斥判断与过期时间设置原子完成；`lock_value` 必须使用全局唯一标识（如 UUID + 线程 ID）。解锁必须用 Lua 脚本把「校验归属 + 删除」合并为原子操作：

```lua
-- KEYS[1]: 锁的 Key
-- ARGV[1]: 当前持锁者唯一标识（如 UUID + threadId）
if redis.call('GET', KEYS[1]) == ARGV[1] then
    return redis.call('DEL', KEYS[1])
else
    return 0
end
```

### 2. 看门狗续期与 Redisson

如果业务执行耗时超过锁的 TTL，锁会自动过期导致并发安全失效。生产环境通常直接使用 **Redisson** 的 `RLock`：

- 底层通过 Hash 结构记录 `threadId -> 重入次数`，天然支持**可重入锁**。
- 当调用 `lock()` 不显式指定 `leaseTime` 时，默认租期 30 秒，并启动 **Watchdog（看门狗）** 定时任务每隔 `leaseTime / 3`（10 秒）自动续期，直到 `unlock()` 或节点宕机。

### 3. 主从异步复制下的锁丢失权衡

Redis 主从复制默认异步：客户端在 Master 加锁成功后，若 Master 尚未同步给 Slave 就宕机，Slave 晋升为新 Master 后锁记录丢失，另一个客户端就能再次加锁。

- 对于允许极小概率重复、下游具备**数据库唯一索引或状态机幂等**的业务，Redisson 单主锁已经足够高效。
- 若对强一致性有极致要求，可考虑基于 Raft/Paxos 的协调组件（如 etcd、ZooKeeper），而非盲目堆砌运维复杂的 RedLock。

---

## 持久化与高可用集群

### 持久化机制选型

- **RDB（快照）**：通过 `fork` 子进程利用操作系统的写时复制（COW）将内存生成紧凑二进制快照文件 `dump.rdb`。恢复速度快，但会丢失最近一次快照之后的写入；内存过大时 `fork` 可能引起毫秒至秒级抖动。
- **AOF（追加日志）**：将每条写命令追加到 `appendonly.aof`。推荐 `appendfsync everysec`，兼顾吞吐与最多丢失 1 秒数据的容忍度。
- **混合持久化（生产默认推荐）**：Redis 4.0+ 支持 `aof-use-rdb-preamble yes`。AOF 重写时前半段写入 RDB 二进制快照、后半段追加增量 AOF 命令，同时获得快速重启与低数据丢失风险。

```ini
# redis.conf 核心持久化与淘汰建议配置
appendonly yes
appendfsync everysec
aof-use-rdb-preamble yes
auto-aof-rewrite-percentage 100
auto-aof-rewrite-min-size 64mb
maxmemory 4gb
maxmemory-policy allkeys-lfu
```

### 集群架构演进

1. **主从复制（Replication）**：读写分离、数据热备，但主节点故障需要人工介入。
2. **哨兵模式（Sentinel）**：由至少 3 个奇数 Sentinel 节点监控主从健康状态并完成自动故障转移（Failover），适合内存总量在单机上限内（通常 ≤ 16GB）的业务。
3. **分片集群（Redis Cluster）**：去中心化架构，将数据划分为 **16384 个哈希槽（Hash Slot）** 分布到多个主从分片，支持水平扩展。需要注意：跨槽多 Key 操作（如 `MGET`、事务、Lua 脚本）会报错 `CROSSSLOT`，必须使用 **Hash Tag**（如 `{order:1001}:detail`、`{order:1001}:items`）强制路由到同一槽位。

---

## Spring Boot 3 集成实战示例

以下基于 **Spring Boot 3.x**、**Spring Data Redis（Lettuce）** 与 **Redisson**，给出一个可直接用于生产参考的缓存配置与防穿透/防击穿工具实现。

### 1. 应用配置（`application.yml`）

注意 Spring Boot 3 中 Redis 配置前缀已从 `spring.redis` 迁移至 `spring.data.redis`：

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379
      password: ${REDIS_PASSWORD:}
      database: 0
      timeout: 2s
      lettuce:
        pool:
          max-active: 32
          max-idle: 16
          min-idle: 4
          max-wait: 1s
```

### 2. 自定义 `RedisTemplate` 序列化配置

默认 `JdkSerializationRedisSerializer` 会写入不可读二进制且强绑定类名，生产应统一为 **Key 用 String、Value 用 JSON**：

```java
package com.example.cache.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        objectMapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);

        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        GenericJackson2JsonRedisSerializer jsonSerializer = new GenericJackson2JsonRedisSerializer(objectMapper);

        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);
        template.afterPropertiesSet();
        return template;
    }
}
```

### 3. 防穿透 + 防击穿 + 随机 TTL 的缓存读取服务

下面演示使用 `StringRedisTemplate` + `ObjectMapper` + `RedissonClient` 实现带空值缓存、互斥锁双检与随机 TTL 的查询模板：

```java
package com.example.cache.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
public class SafeCacheClient {

    private static final String NULL_PLACEHOLDER = "__NULL__";

    private final StringRedisTemplate redisTemplate;
    private final RedissonClient redissonClient;
    private final ObjectMapper objectMapper;

    public SafeCacheClient(StringRedisTemplate redisTemplate,
                           RedissonClient redissonClient,
                           ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.redissonClient = redissonClient;
        this.objectMapper = objectMapper;
    }

    public <T> T queryWithMutex(String key,
                                Class<T> type,
                                Duration baseTtl,
                                Supplier<T> dbFallback) {
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            return parseCached(cached, type);
        }

        RLock lock = redissonClient.getLock("lock:cache:" + key);
        boolean locked = false;
        try {
            // 最多等待 1 秒获取锁；不传 leaseTime 以启用 Watchdog 自动续期
            locked = lock.tryLock(1, TimeUnit.SECONDS);
            if (!locked) {
                // 获取锁超时，短暂退避后尝试读缓存，避免大量请求直接穿透到 DB
                Thread.sleep(50);
                String retry = redisTemplate.opsForValue().get(key);
                return retry != null ? parseCached(retry, type) : null;
            }

            // Double Check：拿到锁后再查一次缓存，防止前一个线程刚重建完
            String doubleChecked = redisTemplate.opsForValue().get(key);
            if (doubleChecked != null) {
                return parseCached(doubleChecked, type);
            }

            T fresh = dbFallback.get();
            if (fresh == null) {
                // 缓存空值防穿透，TTL 设短并加入抖动
                long nullSeconds = 30 + ThreadLocalRandom.current().nextLong(30);
                redisTemplate.opsForValue().set(key, NULL_PLACEHOLDER, Duration.ofSeconds(nullSeconds));
                return null;
            }

            // 基础 TTL + 0~20% 随机抖动，防止缓存雪崩
            long jitterSeconds = ThreadLocalRandom.current().nextLong(Math.max(1, baseTtl.toSeconds() / 5));
            Duration finalTtl = baseTtl.plusSeconds(jitterSeconds);
            redisTemplate.opsForValue().set(key, toJson(fresh), finalTtl);
            return fresh;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while rebuilding cache for key: " + key, e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    private <T> T parseCached(String raw, Class<T> type) {
        if (NULL_PLACEHOLDER.equals(raw)) {
            return null;
        }
        try {
            return objectMapper.readValue(raw, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize cached value", e);
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize cache value", e);
        }
    }
}
```

### 4. 纯 Redis Lua 分布式锁释放示例（无 Redisson 时）

若项目未引入 Redisson，可借助 Spring Data Redis 的 `DefaultRedisScript` 执行原子解锁：

```java
DefaultRedisScript<Long> unlockScript = new DefaultRedisScript<>();
unlockScript.setResultType(Long.class);
unlockScript.setScriptText(
        "if redis.call('GET', KEYS[1]) == ARGV[1] then " +
        "  return redis.call('DEL', KEYS[1]) " +
        "else return 0 end");

Long released = redisTemplate.execute(unlockScript, List.of(lockKey), lockValue);
```

---

## 生产踩坑与最佳实践

1. **严禁在生产执行 `KEYS *`、`FLUSHALL`、`HGETALL`（超大 Hash）**：单线程架构下一次慢命令就会阻塞所有业务请求。运维排查必须用 `SCAN` / `HSCAN` 渐进式迭代，并通过 `rename-command` 或 ACL 禁用高危命令。
2. **BigKey 识别与拆分**：单个 String 超过 10KB、集合元素超过 5000 个即为潜在 BigKey，会导致网卡打满、集群分片倾斜与删除阻塞。使用 `redis-cli --bigkeys` 定期巡检；大 Hash 按 ID 取模拆分为多个子桶；删除大 Key 务必使用异步非阻塞命令 `UNLINK` 替代 `DEL`。
3. **HotKey 流量倾斜治理**：单个热点 Key QPS 超过数万可能打爆单一分片 CPU。可通过 `redis-cli --hotkeys`（需开启 LFU）发现，解决方案包括**应用侧 Caffeine 本地二级缓存**或将热点 Key 复制为 `key#1..N` 多副本分散到不同槽位。
4. **缓存与数据库双写一致性**：优先采用 **Cache-Aside（旁路缓存）** 模式——**先更新数据库，再删除缓存**（而非更新缓存，避免并发乱序写脏数据）；若删除失败，借助消息队列重试或监听 MySQL Binlog（如 Canal）异步删缓存兜底。
5. **批量读写善用 Pipeline**：循环执行 100 次单条 `GET`/`SET` 会产生 100 次网络 RTT，改用 `executePipelined` 合并为一次网络往返，吞吐可提升一个数量级；同时注意单次 Pipeline 命令数控制在几百到一千条以内，避免阻塞其它连接。

---

## 小结

用好 Redis 的关键不在于记住上百条命令，而是把握住**内存模型、单线程特性与分布式一致性边界**：

- 根据访问模式与数据规模合理选择数据结构，严防 BigKey 与 HotKey；
- 用「参数校验 + 空值/布隆 + 互斥锁双检 + 随机 TTL」成体系化解穿透、击穿、雪崩；
- 分布式锁务必保证原子加锁、唯一归属校验与合理续期，同时在业务层保留幂等兜底；
- 生产环境开启混合持久化与合理的 `maxmemory-policy`，结合慢日志（`SLOWLOG GET`）与监控指标持续治理。
