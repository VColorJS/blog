---
title: "Elasticsearch 搜索实战：倒排索引、IK 分词、深分页与 MySQL 同步"
slug: "elasticsearch-search-in-practice"
excerpt: "深入拆解 Elasticsearch 倒排索引与近实时检索原理，结合中文 IK 分词与显式 Mapping 设计、DSL 复合查询、search_after + PIT 深分页方案，以及基于 Binlog 的 MySQL 增量同步架构与生产避坑实践。"
status: "PUBLISHED"
draft: false
categories:
  - "后端中间件"
tags:
  - "Elasticsearch"
  - "搜索引擎"
  - "MySQL"
  - "数据同步"
---

## 适用场景

当业务检索需求超越了 MySQL 的单表索引能力——例如模糊关键字全文检索、多维度自由组合筛选、按相关性打分排序、亿级日志聚合分析时，关系型数据库的 `LIKE '%keyword%'` 会触发全表扫描，响应时间迅速恶化。Elasticsearch（基于 Apache Lucene 构建）专为解决这类问题而生：

- **站内全文检索**：商品搜索、文档与博客全文检索、拼音/同义词/高亮摘要展示。
- **复杂多条件筛选与聚合**：订单中心或管理后台按时间范围、状态、标签、价格区间任意组合过滤，并实时统计各维度分布（Faceted Search）。
- **日志与可观测性分析**：ELK / EFK 体系集中存储应用日志、审计日志与 APM 链路数据。
- **地理位置与向量混合检索**：附近门店（`geo_distance`）、RAG 语义向量检索（`knn`）与关键词 BM25 混合召回。

> **架构定位铁律**：在绝大多数业务系统中，Elasticsearch 应当定位为**只读/衍生检索视图**，而非主存储（Source of Truth）；核心交易数据仍应以 MySQL 等强事务数据库为准。

---

## 核心原理

### 1. 倒排索引（Inverted Index）

传统关系型数据库通过主键查找文档内容（正排），而 Elasticsearch 通过**词项（Term）反向定位文档 ID 列表**：

- **Posting List（倒排表）**：记录包含某个 Term 的所有 `doc_id`、词频（TF）和位置（Position），底层采用 Frame of Reference（FOR）与 Roaring Bitmap 压缩，不仅体积小，还支持按位高速求交集（`AND`）与并集（`OR`）。
- **Term Dictionary（词项字典）**：将所有 Term 排序后存入磁盘，支持二分查找。
- **Term Index（词项索引）**：常驻内存的 **FST（Finite State Transducer，有限状态转换器）** 前缀树结构，极大压缩前缀存储并快速定位 Term Dictionary 的磁盘偏移，通常只需一次磁盘寻道即可查到 Posting List。

### 2. 近实时搜索（NRT）与 Segment 不可变性

Lucene 的索引文件由多个**不可变（Immutable）的 Segment** 组成，写入流程如下：

1. 文档先写入内存 `Indexing Buffer`，同时顺序追加到磁盘 `Translog`（保证崩溃不丢数据）。
2. 默认每隔 **1 秒**执行一次 `refresh`：将内存缓冲生成新的 Segment 写入操作系统 **FileSystem Cache**，此时文档即可被搜索（这就是「近实时」的由来）。
3. 当 `Translog` 达到阈值或周期性触发 `flush` 时，才调用 `fsync` 落盘并清空旧 Translog。
4. 后台持续执行 **Segment Merge**，将零碎小 Segment 合并为大 Segment，并真正物理清理标记为删除（`.del`）的文档。

### 3. 分布式路由与分片

一个 Index 由多个 **Primary Shard（主分片）** 组成，每个主分片可配置若干 **Replica Shard（副本分片）**。文档写入时按如下公式确定路由分片：

```text
shard_num = hash(_routing) % number_of_primary_shards
```

默认 `_routing` 为文档 `_id`。**因此 `number_of_primary_shards` 在索引创建后无法直接修改**，必须提前规划或结合别名（Alias）+ Reindex 平滑迁移。

---

## Mapping 设计与中文 IK 分词

切勿在生产依赖动态映射（Dynamic Mapping）自动猜字段类型，否则极易出现数字被当成文本、字段数爆炸（超过 `index.mapping.total_fields.limit` 默认 1000）等问题。

### 1. 中文 IK 分词黄金组合

安装 `analysis-ik` 插件后，IK 提供两种分词模式：

- **`ik_max_word`（细粒度切分）**：穷尽词库组合，如「分布式缓存架构」切分为 `分布式`、`分布`、`缓存`、`架构` 等，**适合作为 `analyzer`（索引期）** 提高召回率。
- **`ik_smart`（粗粒度切分）**：做最粗粒度的语义切分，**适合作为 `search_analyzer`（查询期）** 提高精准度、避免无关噪声词召回。

### 2. 推荐索引创建模板（含多字段与显式 Mapping）

```json
PUT /articles_v1
{
  "settings": {
    "number_of_shards": 3,
    "number_of_replicas": 1,
    "refresh_interval": "1s"
  },
  "mappings": {
    "dynamic": "strict",
    "properties": {
      "id": { "type": "long" },
      "slug": { "type": "keyword" },
      "title": {
        "type": "text",
        "analyzer": "ik_max_word",
        "search_analyzer": "ik_smart",
        "fields": {
          "raw": { "type": "keyword", "ignore_above": 256 }
        }
      },
      "content": {
        "type": "text",
        "analyzer": "ik_max_word",
        "search_analyzer": "ik_smart"
      },
      "category": { "type": "keyword" },
      "tags": { "type": "keyword" },
      "status": { "type": "keyword" },
      "view_count": { "type": "integer" },
      "publish_at": { "type": "date" },
      "updated_at": { "type": "date" }
    }
  }
}
```

同时绑定**读/写别名**，为后续零停机重建索引留好退路：

```json
POST /_aliases
{
  "actions": [
    { "add": { "index": "articles_v1", "alias": "articles_read" } },
    { "add": { "index": "articles_v1", "alias": "articles_write", "is_write_index": true } }
  ]
}
```

---

## DSL 复合查询实战

写好 DSL 的核心原则是**明确区分 Query Context 与 Filter Context**：

- **`must` / `should`（Query Context）**：需要计算相关性评分（BM25 `_score`），无法缓存查询结果。
- **`filter` / `must_not`（Filter Context）**：仅做「是/否」布尔过滤，**不计算评分**，且自动利用 Bitset Filter Cache，性能远高于 `must`。

下面是一条融合全文权重加权（标题权重 3 倍于正文）、精确过滤、高亮与分类聚合的典型生产查询：

```json
POST /articles_read/_search
{
  "from": 0,
  "size": 10,
  "_source": ["id", "slug", "title", "category", "tags", "view_count", "publish_at"],
  "query": {
    "bool": {
      "must": [
        {
          "multi_match": {
            "query": "Redis 分布式锁",
            "fields": ["title^3", "content"],
            "type": "best_fields"
          }
        }
      ],
      "filter": [
        { "term": { "status": "PUBLISHED" } },
        { "terms": { "tags": ["Redis", "Spring Boot"] } },
        {
          "range": {
            "publish_at": {
              "gte": "2026-01-01T00:00:00Z"
            }
          }
        }
      ]
    }
  },
  "highlight": {
    "pre_tags": ["<mark>"],
    "post_tags": ["</mark>"],
    "fields": {
      "title": {},
      "content": { "fragment_size": 120, "number_of_fragments": 2 }
    }
  },
  "aggs": {
    "by_category": {
      "terms": { "field": "category", "size": 10 }
    }
  }
}
```

---

## 深分页难题与正确解法

### 1. 为什么 `from + size` 不能用于深分页？

假设索引有 5 个主分片，用户请求 `from=10000, size=20`：

1. 协调节点必须向 **5 个分片分别请求前 10020 条**数据（共拉取 50100 条）。
2. 协调节点在内存中对这 50100 条归并排序后，丢弃前 10000 条，仅返回最后 20 条。

随着页码加深，CPU 与 JVM 堆内存开销呈线性爆炸，因此 Elasticsearch 默认限制 `index.max_result_window = 10000`。**绝对不要粗暴调大 `max_result_window` 到百万级，这会直接导致节点 OOM！**

### 2. 推荐方案：`search_after` + PIT（Point in Time）

对于「下拉加载更多 / 无限滚动」场景，使用 `search_after` 传入上一页最后一条记录的排序值（`sort`），每个分片直接跳过之前的数据，开销恒定。为防止翻页过程中有新数据写入导致重复或漏项，Elasticsearch 8.x 推荐配合 **PIT（轻量只读快照视图）** 使用：

```json
// 第 1 步：创建 PIT 快照，存活 2 分钟
POST /articles_read/_pit?keep_alive=2m
// 返回示例：{"id": "46ToAwMDaWR5..."}

// 第 2 步：首次查询（必须包含唯一决胜字段如 id，防止排序值相同时顺序漂移）
POST /_search
{
  "size": 20,
  "pit": {
    "id": "46ToAwMDaWR5...",
    "keep_alive": "2m"
  },
  "query": {
    "term": { "status": "PUBLISHED" }
  },
  "sort": [
    { "publish_at": "desc" },
    { "id": "desc" }
  ]
}

// 第 3 步：下一页携带上一页最后一条命中的 sort 数组作为 search_after
POST /_search
{
  "size": 20,
  "pit": {
    "id": "46ToAwMDaWR5...",
    "keep_alive": "2m"
  },
  "query": {
    "term": { "status": "PUBLISHED" }
  },
  "sort": [
    { "publish_at": "desc" },
    { "id": "desc" }
  ],
  "search_after": [1798081797000, 1024]
}
```

> **提示**：查询结束后可调用 `DELETE /_pit` 及时释放快照资源；旧版 `scroll` 仅适合离线全量数据导出，严禁用于面向 C 端用户的实时分页查询；业务交互层面（如 Google/电商搜索）也通常直接限制最多展示前 100 页。

---

## 与 MySQL 数据同步架构与代码实践

### 1. 为什么不推荐业务代码直接双写？

在业务 Service 中先写 MySQL 再写 ES，存在三大致命问题：代码强耦合、网络超时或进程崩溃导致两边不一致、并发更新时先发后至把旧数据覆盖到 ES。

### 2. 生产标准架构：Binlog + MQ 异步增量同步

```text
MySQL (Binlog ROW 模式)
   │
   ▼  Canal / Debezium 实时解析变更事件
Kafka (按主键 id 分区保证单条记录有序)
   │
   ▼  同步消费服务（批量 Bulk API + 幂等版本控制）
Elasticsearch (articles_write 别名)
```

关键工程细节：

1. **全量 + 增量无缝衔接**：先记录当前 Binlog 位点，启动全量分批导入（按主键游标分页 `WHERE id > last_id ORDER BY id LIMIT 1000`），同时消费增量 Kafka 消息；使用文档 `updated_at` 毫秒时间戳作为外部版本号（`version_type=external`）或按主键分区保序，防止旧消息覆盖新数据。
2. **定时对账补偿**：每天低峰期抽样或按 `updated_at` 范围比对 MySQL 与 ES 的文档数及关键字段，修复极端故障残留差异。

### 3. 官方 Java API Client（8.x）批量写入与查询示例

Elasticsearch 8.x 已废弃旧版 `RestHighLevelClient`，应使用官方强类型客户端 `co.elastic.clients:elasticsearch-java`：

```java
package com.example.search;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class ArticleSearchService {

    private static final Logger log = LoggerFactory.getLogger(ArticleSearchService.class);
    private static final String READ_ALIAS = "articles_read";
    private static final String WRITE_ALIAS = "articles_write";

    private final ElasticsearchClient esClient;

    public ArticleSearchService(ElasticsearchClient esClient) {
        this.esClient = esClient;
    }

    /**
     * 批量幂等同步文章到 Elasticsearch（由 Kafka 消费者调用）
     */
    public void bulkUpsert(List<ArticleDoc> docs) throws IOException {
        if (docs == null || docs.isEmpty()) {
            return;
        }
        BulkRequest.Builder br = new BulkRequest.Builder();
        for (ArticleDoc doc : docs) {
            br.operations(op -> op.index(idx -> idx
                    .index(WRITE_ALIAS)
                    .id(String.valueOf(doc.id()))
                    .document(doc)));
        }
        BulkResponse response = esClient.bulk(br.build());
        if (response.errors()) {
            response.items().stream()
                    .filter(item -> item.error() != null)
                    .forEach(item -> log.error("Bulk index failed for id={}, reason={}",
                            item.id(), item.error().reason()));
            throw new IllegalStateException("Elasticsearch bulk upsert contains failures");
        }
    }

    /**
     * 关键词检索 + 状态过滤
     */
    public List<ArticleDoc> searchPublished(String keyword, int page, int size) throws IOException {
        int from = Math.max(0, (page - 1) * size);
        SearchResponse<ArticleDoc> response = esClient.search(s -> s
                        .index(READ_ALIAS)
                        .from(from)
                        .size(size)
                        .query(q -> q.bool(b -> b
                                .must(m -> m.multiMatch(mm -> mm
                                        .query(keyword)
                                        .fields("title^3", "content")))
                                .filter(f -> f.term(t -> t
                                        .field("status")
                                        .value("PUBLISHED"))))),
                ArticleDoc.class);

        return response.hits().hits().stream()
                .map(Hit::source)
                .toList();
    }

    public record ArticleDoc(
            Long id,
            String slug,
            String title,
            String content,
            String category,
            List<String> tags,
            String status,
            Integer viewCount,
            String publishAt
    ) {}
}
```

---

## 生产踩坑与最佳实践

1. **JVM 堆内存上限不超过 31GB**：给 ES 分配堆内存遵循两条原则——**不超过物理内存的 50%**（其余留给操作系统 PageCache 缓存 Lucene Segment），且**绝对不要超过 31GB**（超过 32GB 会导致 JVM 指针压缩 Compressed OOPs 失效，可用内存反降且 GC 停顿剧增）。
2. **合理规划分片数与单分片大小**：单个分片体积建议控制在 **10GB ~ 50GB**（检索类偏 10~30GB，日志类偏 30~50GB）。过多小分片会耗尽节点堆内存与集群元数据同步资源；单个数据节点承载的分片数建议控制在每 GB 堆内存不超过 20 个。
3. **禁止对 `text` 字段开启 `fielddata` 排序聚合**：`text` 字段没有 `doc_values`，开启 `fielddata` 会把全量倒排词项加载进 JVM 堆极易 OOM。需要排序或聚合的字符串字段，一律通过多字段 `fields.raw`（`keyword` 类型）操作。
4. **写入密集场景善用 Bulk 与调整 `refresh_interval`**：单条逐个写 ES 开销巨大，同步任务务必攒批 `Bulk`（单批 5MB~15MB 为宜）；全量导数期间可将索引 `refresh_interval` 临时调为 `-1`、`number_of_replicas` 设为 `0`，导入完成后再恢复并执行 `forcemerge`。
5. **警惕关联查询，用宽表反范式替代 `join`**：Elasticsearch 不是关系型数据库，`nested` 与 `join` 父子文档都会显著放大写入与查询内存开销。在同步进 ES 之前，优先在消费端将分类、标签、作者名等少量属性组装成扁平宽表文档。

---

## 小结

把 Elasticsearch 用稳、用快，需要同时理解其 Lucene 底层与分布式特性：

- 坚持显式 Mapping 与 `ik_max_word`（索引）+ `ik_smart`（查询）的中文分词组合，严格区分 `text` 与 `keyword`；
- 写 DSL 时把无需评分的精确条件全部放进 `filter` 享受缓存加速；
- 杜绝超深 `from + size`，根据场景采用 `search_after + PIT` 或业务层页码限制；
- 通过 Binlog（Canal/Debezium）+ Kafka + Bulk API 实现 MySQL 到 ES 的解耦同步，并用别名 Alias 为未来的 Mapping 变更留出零停机升级通道。
