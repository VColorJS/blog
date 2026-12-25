---
title: "Nginx 反向代理实战：负载均衡、HTTPS、限流与生产排障"
slug: "nginx-reverse-proxy-in-practice"
excerpt: "面向后端与运维工程师的 Nginx 生产实战手册，覆盖多进程事件模型、反向代理与负载均衡、HTTPS 安全加固、漏桶限流、缓存与 Gzip 优化、完整配置模板及 502/504/499 排障指南。"
status: "PUBLISHED"
draft: false
categories:
  - "后端中间件"
tags:
  - "Nginx"
  - "反向代理"
  - "负载均衡"
  - "运维"
---

## 适用场景

Nginx 几乎是现代 Web 服务架构的标配流量入口，凭借极低的内存占用与出色的 C10K/C100K 并发处理能力，广泛应用于：

- **统一入口与反向代理**：隐藏内部微服务端口，按域名或路径将流量路由至后端 Spring Boot、Go、Node.js 等应用。
- **七层负载均衡与故障摘除**：在多个应用实例间分摊流量，支持权重、最少连接、一致性哈希及自动摘除异常节点。
- **HTTPS 终结（TLS Termination）**：在边缘层统一管理证书与加密卸载，降低后端业务服务 CPU 开销。
- **静态资源托管与边缘缓存**：高效分发前端构建产物（JS/CSS/图片），开启 Gzip/Brotli 压缩与反代缓存。
- **入口安全防护与限流**：针对恶意爬虫、突发流量实施 IP/接口级限流与并发连接保护。

---

## 核心原理

### 1. Master + Worker 事件驱动架构

Nginx 启动后会运行一个 **Master 进程**和若干个 **Worker 进程**（通常设置为 CPU 核数 `worker_processes auto;`）：

- **Master 进程**：负责读取校验配置、管理 Worker 生命周期、接收信号执行热重载（`nginx -s reload`）与平滑升级，不直接处理业务请求。
- **Worker 进程**：每个 Worker 是单线程、非阻塞、基于 `epoll`（Linux）或 `kqueue`（macOS/BSD）的事件循环。单个 Worker 即可轻松维持数万并发长连接，内存开销极低。
- **零停机重载**：执行 `nginx -s reload` 时，Master 校验新配置后启动新 Worker 接收新连接，旧 Worker 处理完手头存量请求后优雅退出，线上业务无感知。

### 2. `location` 匹配优先级

写错 `location` 顺序是路由异常的头号原因，Nginx 按以下严格顺序匹配：

1. **精确匹配** `location = /health`（最高优先级，命中即停止）。
2. **优先前缀匹配** `location ^~ /static/`（命中后不再检查正则）。
3. **正则匹配** `location ~ \.php$`（区分大小写）与 `location ~* \.(jpg|png)$`（不区分大小写），按配置文件中**出现顺序**优先命中。
4. **普通前缀匹配** `location /api/`（取最长前缀命中，但若未命中正则才生效）。

---

## 反向代理与负载均衡

### 1. 常用负载均衡算法

- **轮询（默认）与加权轮询（`weight`）**：适配机器规格不一致或灰度放量。
- **最少连接（`least_conn`）**：把新请求派发给当前活跃连接最少的节点，适合接口耗时差异较大的业务。
- **会话粘滞（`ip_hash` / `hash $request_uri consistent`）**：`ip_hash` 在企业 NAT 出口环境下易流量倾斜；缓存类上游推荐使用一致性哈希 `hash ... consistent` 减少扩缩容时的缓存失效。

### 2. 上游长连接与真实 IP 透传

默认情况下，Nginx 访问上游使用 HTTP/1.0 短连接，高并发下会产生大量 `TIME_WAIT` 端口耗尽。生产必须配置上游 `keepalive` 并透传客户端真实信息：

```nginx
upstream backend_api {
    least_conn;
    server 10.0.1.11:8080 weight=2 max_fails=3 fail_timeout=15s;
    server 10.0.1.12:8080 weight=2 max_fails=3 fail_timeout=15s;
    server 10.0.1.13:8080 backup;

    # 保持到上游的空闲长连接数（每个 Worker 独立计算）
    keepalive 64;
    keepalive_timeout 60s;
}
```

- `max_fails=3 fail_timeout=15s`：15 秒内连续失败 3 次则临时摘除该节点 15 秒，实现开箱即用的被动健康检查。
- 代理块中必须配套 `proxy_http_version 1.1;` 与 `proxy_set_header Connection "";`，上游长连接才会真正生效。

---

## HTTPS 安全配置

生产环境应禁用已淘汰的 TLS 1.0/1.1，启用 HTTP/2、会话复用、OCSP Stapling 及 HSTS，并将 80 端口统一 301 重定向到 HTTPS：

```nginx
server {
    listen 80;
    listen [::]:80;
    server_name api.example.com;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl;
    listen [::]:443 ssl;
    http2 on;
    server_name api.example.com;

    ssl_certificate     /etc/nginx/certs/api.example.com/fullchain.pem;
    ssl_certificate_key /etc/nginx/certs/api.example.com/privkey.pem;

    # 仅保留 TLS 1.2 / 1.3
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers ECDHE-ECDSA-AES128-GCM-SHA256:ECDHE-RSA-AES128-GCM-SHA256:ECDHE-ECDSA-AES256-GCM-SHA384:ECDHE-RSA-AES256-GCM-SHA384;
    ssl_prefer_server_ciphers off;

    # TLS 会话缓存，减少重复握手延迟
    ssl_session_cache shared:SSL:20m;
    ssl_session_timeout 1d;
    ssl_session_tickets off;

    # 安全响应头（确认全站 HTTPS 稳定后再开启 HSTS）
    add_header Strict-Transport-Security "max-age=31536000; includeSubDomains" always;
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
}
```

> **提示**：Nginx 1.25.1+ 推荐使用独立指令 `http2 on;` 替代旧写法 `listen 443 ssl http2;`；若使用更早版本，可改回 `listen 443 ssl http2;`。

---

## 限流、缓存与 Gzip 优化

### 1. 基于漏桶算法的请求与连接限流

`ngx_http_limit_req_module` 通过共享内存区追踪客户端速率，`ngx_http_limit_conn_module` 限制单 IP 同时打开的连接数：

```nginx
# 放在 http {} 块中
# 10m 共享内存约可存储 16 万个 IP 状态；限制单 IP 平均每秒 20 次请求
limit_req_zone  $binary_remote_addr zone=api_rate:10m rate=20r/s;
limit_conn_zone $binary_remote_addr zone=ip_conn:10m;
limit_req_status  429;
limit_conn_status 429;
```

在具体 `location` 中引用：

```nginx
location /api/ {
    # 允许突发 40 个请求立即放行（nodelay），超出部分立即返回 429
    limit_req zone=api_rate burst=40 nodelay;
    limit_conn ip_conn 30;
    proxy_pass http://backend_api;
}
```

### 2. 反向代理缓存（Proxy Cache）

对于高频读取、实时性要求秒级到分钟级的公开接口或文章详情页，可在 Nginx 层开启磁盘+内存元数据缓存，极大减轻应用压力：

```nginx
# 放在 http {} 块中
proxy_cache_path /var/cache/nginx/api_cache
                 levels=1:2
                 keys_zone=api_cache:50m
                 max_size=2g
                 inactive=60m
                 use_temp_path=off;
```

```nginx
location /api/public/ {
    proxy_cache api_cache;
    proxy_cache_key "$scheme$request_method$host$request_uri";
    proxy_cache_valid 200 302 1m;
    proxy_cache_valid 404 10s;
    # 防止缓存失效时并发回源击穿后端
    proxy_cache_lock on;
    proxy_cache_lock_timeout 5s;
    # 后端短暂故障时先返回过期缓存兜底
    proxy_cache_use_stale error timeout updating http_500 http_502 http_503 http_504;
    add_header X-Cache-Status $upstream_cache_status always;

    proxy_pass http://backend_api;
}
```

### 3. Gzip 压缩配置

只对文本类内容开启压缩，切勿对已经压缩过的图片（JPG/PNG/WebP）或视频再次 Gzip，否则白白消耗 CPU：

```nginx
gzip on;
gzip_vary on;
gzip_proxied any;
gzip_comp_level 5;
gzip_min_length 1k;
gzip_types
    text/plain
    text/css
    text/xml
    application/json
    application/javascript
    application/xml
    application/rss+xml
    image/svg+xml;
```

---

## 完整生产配置模板与排障指南

### 1. 常用可运行配置模板（前后端分离 + API 反代 + WebSocket）

```nginx
# /etc/nginx/conf.d/app.conf
map $http_upgrade $connection_upgrade {
    default upgrade;
    ''      '';
}

log_format main_ext '$remote_addr - $remote_user [$time_local] "$request" '
                    '$status $body_bytes_sent "$http_referer" '
                    '"$http_user_agent" rt=$request_time '
                    'urt="$upstream_response_time" uaddr="$upstream_addr"';

server {
    listen 80;
    server_name app.example.com;

    access_log /var/log/nginx/app.access.log main_ext;
    error_log  /var/log/nginx/app.error.log warn;

    client_max_body_size 20m;

    # 1. 后端 REST API 反向代理
    location /api/ {
        proxy_pass http://backend_api;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        proxy_connect_timeout 5s;
        proxy_send_timeout    30s;
        proxy_read_timeout    30s;
    }

    # 2. WebSocket 代理
    location /ws/ {
        proxy_pass http://backend_api;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;
        proxy_set_header Host $host;
        proxy_read_timeout 3600s;
    }

    # 3. 静态资源强缓存
    location ~* \.(js|css|woff2|png|jpg|jpeg|webp|svg|ico)$ {
        root /var/www/frontend;
        expires 30d;
        add_header Cache-Control "public, immutable";
        access_log off;
    }

    # 4. SPA 前端路由兜底
    location / {
        root /var/www/frontend;
        index index.html;
        try_files $uri $uri/ /index.html;
    }
}
```

### 2. 高频故障排障命令与思路

```bash
# 1. 校验语法并查看生效的完整展开配置
nginx -t
nginx -T | grep -n "proxy_pass"

# 2. 平滑重载配置（不中断现有连接）
nginx -s reload

# 3. 按状态码与上游耗时快速定位慢请求 / 5xx
awk '$9 ~ /^5/ {print $0}' /var/log/nginx/app.access.log | tail -n 30
```

| 现象/状态码 | 常见根因 | 排查重点 |
| :--- | :--- | :--- |
| **502 Bad Gateway** | 上游进程未启动、崩溃、拒绝连接或响应头过大 | 检查 `error.log` 是否出现 `Connection refused` 或 `upstream sent too big header`（可调大 `proxy_buffer_size`） |
| **504 Gateway Timeout** | 后端处理时间超过 `proxy_read_timeout` | 对比日志中 `rt` 与 `urt`，排查后端慢 SQL、死锁或外部 RPC 超时 |
| **413 Payload Too Large** | 上传文件超过默认的 `1m` 限制 | 调大 `client_max_body_size`（如 `20m`）并同步核对后端上传限制 |
| **499 Client Closed Request** | 服务端尚未响应，客户端就主动断开了连接 | 常见于前端超时时间短于接口耗时，或用户频繁刷新页面 |

---

## 生产踩坑与最佳实践

1. **`proxy_pass` 末尾斜杠 `/` 的隐蔽差异**：
   - `location /api/ { proxy_pass http://backend_api; }`（**无尾部斜杠**）：请求 `/api/users` 会原样转发为 `/api/users`。
   - `location /api/ { proxy_pass http://backend_api/; }`（**有尾部斜杠**）：会剥离匹配前缀 `/api/`，转发为 `/users`。改配置时务必核对这一字符。
2. **`add_header` 的继承覆盖陷阱**：Nginx 规定，如果子块（如 `location`）中定义了任意一条 `add_header`，那么父块（`server` / `http`）中所有的 `add_header`（如安全头、CORS 头）都会**全部失效**，不会合并继承！解决办法是在 `location` 中补齐必要头信息或抽成 `include snippets/security-headers.conf;`。
3. **容器化环境下的上游 DNS 缓存问题**：Nginx 启动时解析 `proxy_pass http://backend:8080` 后会缓存 IP；当 Docker/K8s 中后端容器重建 IP 变更时，会导致持续 502。解决方式是在 `location` 中显式配置 `resolver 127.0.0.11 valid=10s;`（Docker 内置 DNS）并将上游地址写成变量 `set $upstream_app backend:8080; proxy_pass http://$upstream_app;`。
4. **文件描述符上限不足**：高并发时 `error.log` 报 `Too many open files`，需在 `nginx.conf` 顶层配置 `worker_rlimit_nofile 65535;` 并同步在 `events {}` 中合理设置 `worker_connections 16384;`。
5. **隐藏版本信息与禁用无用方法**：配置 `server_tokens off;` 隐藏 Nginx 版本号，减少自动化漏洞扫描暴露面。

---

## 小结

Nginx 不仅是「转发几行配置」的反向代理工具，更是整套后端架构的性能屏障与安全前哨：

- 掌握 `location` 优先级与 `proxy_pass` 斜杠规则，避免低级路由故障；
- 生产反代必配上游 `keepalive`、真实 IP 透传、合理超时与扩展访问日志（含 `rt`/`urt`）；
- 组合 TLS 1.3、漏桶限流、反代缓存与 Gzip，用极低成本换取更高的吞吐与稳定性；
- 每次变更前坚持 `nginx -t` 校验再 `reload`，并把 502/504/499 日志分析纳入常规排障清单。
