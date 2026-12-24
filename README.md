# My Blog · 个人技术博客

一个前后端分离的个人技术博客系统：**Nuxt 3 SSR 公开站点 + 管理后台**，**Spring Boot 3 + MyBatis-Plus + MySQL 8** 后端，支持用 **Docker Compose + Caddy** 在自有服务器上一键部署（自动 HTTPS）。

## 功能

**公开站点（响应式，支持移动端与暗色主题）**

- 首页文章列表 + 分页、文章详情（Markdown 渲染、代码高亮、目录 TOC）
- 默认暗色科技风界面（终端卡片、网格光效、渐变标题），支持明暗切换
- 标签、分类浏览；站内搜索（MySQL FULLTEXT ngram + LIKE 兜底），顶部搜索框支持 `⌘/Ctrl + K` 快捷唤起与实时结果
- 文章评论（提交后进入待审核，管理员通过后展示，支持回复）
- 阅读量统计（按 IP 30 分钟去重）、SEO meta

**管理后台（`/admin`）**

- 管理员登录（Spring Security + JWT，httpOnly Cookie）
- 文章 CRUD：Markdown 编辑器（工具栏 + 实时预览）、摘要、封面图上传、标签/分类、slug
- 草稿 / 立即发布 / 定时发布
- `.md` 文件批量导入（YAML frontmatter）与导出
- 标签、分类管理；评论审核（通过 / 驳回 / 删除）
- 仪表盘（总阅读、文章数、待审评论、近 14 天阅读趋势、热门文章 Top 5）
- 站点设置（标题、副标题、描述、关于、社交链接）

## 技术栈

| 层 | 选型 |
|---|---|
| 前端 | Nuxt 3（SSR）、Vue 3、Tailwind CSS、@nuxtjs/color-mode、markdown-it、highlight.js、sanitize-html |
| 后端 | Spring Boot 3.5、Java 21、Spring Security、JWT（jjwt）、MyBatis-Plus 3.5、Flyway |
| 数据库 | MySQL 8（utf8mb4，FULLTEXT ngram） |
| 部署 | Docker 多阶段构建、docker compose、Caddy（自动 HTTPS） |

## 目录结构

```
my_blog/
├── backend/                      # Spring Boot 3 + MyBatis-Plus
│   ├── src/main/java/com/example/blog/
│   │   ├── controller/ service/ mapper/ entity/ dto/ vo/
│   │   ├── security/ config/ task/ common/
│   │   └── BlogApplication.java
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/V1__init.sql   # Flyway 建表脚本
│   ├── src/test/                 # 单元测试
│   ├── pom.xml
│   └── Dockerfile
├── frontend/                     # Nuxt 3（公开站点 + /admin 后台）
│   ├── pages/ components/ layouts/ composables/ utils/ types/
│   ├── nuxt.config.ts
│   └── Dockerfile
├── docker-compose.yml            # mysql + backend + frontend + caddy (+backup)
├── Caddyfile
├── .env.example
└── README.md
```

## 本地开发

### 前置条件

- JDK 21、Maven 3.9+
- Node.js 22+、npm
- MySQL 8（本机或 Docker）

### 1. 准备数据库

```sql
CREATE DATABASE my_blog CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'blog'@'localhost' IDENTIFIED BY 'blog123456';
GRANT ALL PRIVILEGES ON my_blog.* TO 'blog'@'localhost';
FLUSH PRIVILEGES;
```

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

- 默认连接 `localhost:3306/my_blog`，账号 `blog / blog123456`（可用环境变量覆盖，见下方）。
- 首次启动由 **Flyway** 自动建表，并创建默认管理员：`admin@example.com / admin123456`（可用 `ADMIN_EMAIL` / `ADMIN_PASSWORD` 覆盖）。
- 后端地址：<http://localhost:8080>，健康检查：`GET /api/health`

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

- 打开 <http://localhost:3000>
- 管理后台：<http://localhost:3000/admin>（未登录会跳转 `/admin/login`）

开发模式下 Nuxt 通过 `nitro.devProxy` 把浏览器发往 `/api`、`/uploads` 的请求代理到 `localhost:8080`；服务端渲染直接访问 `NUXT_API_BASE`。

## 环境变量

### 后端（`backend/src/main/resources/application.yml` 中均有默认值）

| 变量 | 默认值 | 说明 |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `my_blog` | MySQL 连接 |
| `DB_USER` / `DB_PASSWORD` | `blog` / `blog123456` | MySQL 账号 |
| `JWT_SECRET` | dev 默认值 | JWT 签名密钥，**至少 32 字节**，生产必须替换 |
| `JWT_EXPIRE_DAYS` | `7` | 登录 Cookie 有效期（天） |
| `JWT_COOKIE_NAME` | `blog_token` | 登录 Cookie 名 |
| `COOKIE_SECURE` | `false` | HTTPS 下设为 `true` |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` / `ADMIN_NAME` | `admin@example.com` / `admin123456` / `Admin` | 首次启动种子管理员 |
| `UPLOAD_DIR` | `./uploads` | 上传图片目录（会挂载为共享卷） |
| `SITE_URL` | `http://localhost:3000` | 允许的 CORS 来源 |
| `SERVER_PORT` | `8080` | 监听端口 |

### 前端（`frontend/.env` 或进程环境）

| 变量 | 默认值 | 说明 |
|---|---|---|
| `NUXT_API_BASE` | `http://localhost:8080` | SSR 访问后端内部地址（生产设为 `http://backend:8080`） |
| `NUXT_PUBLIC_SITE_URL` | `http://localhost:3000` | 对外站点 URL |

## 部署到自有服务器（Docker Compose + Caddy）

1. 服务器安装 Docker 与 Docker Compose 插件；把域名 A 记录指向服务器，并放通 80/443。
2. 复制并修改环境变量：

   ```bash
   cp .env.example .env
   # 编辑 .env：DB_PASSWORD、MYSQL_ROOT_PASSWORD、ADMIN_PASSWORD、JWT_SECRET、SITE_DOMAIN、SITE_URL、COOKIE_SECURE
   ```

3. 构建并启动：

   ```bash
   docker compose up -d --build
   ```

   compose 会启动 `mysql`、`backend`、`frontend`、`caddy`。Caddy 首次访问时自动申请 HTTPS 证书。

4. 访问 `https://<SITE_DOMAIN>`，管理后台 `https://<SITE_DOMAIN>/admin`。

5. 常用运维命令：

   ```bash
   docker compose logs -f backend      # 查看后端日志
   docker compose ps                   # 查看容器状态
   docker compose up -d --build        # 更新代码后重新构建并滚动重启
   docker compose down                 # 停止（数据在命名卷中，不会丢失）
   ```

6. 数据备份（可选，默认不开启）：

   ```bash
   docker compose --profile backup up -d
   # 备份文件写入 ./backups/，保留最近 14 天；也可手动：
   # docker compose exec mysql mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" my_blog > backup.sql
   ```

> **重要**
> - `JWT_SECRET` 必须替换为长随机串（如 `openssl rand -base64 48`）。
> - HTTPS 访问时 `COOKIE_SECURE=true`；若临时用 http 调试则设为 `false`。
> - `ADMIN_PASSWORD` 仅在**首次启动、用户表为空**时生效；部署后请立刻用强密码初始化。
> - 图片保存在命名卷 `uploads` 中；`mysql_data` 保存数据库。迁移服务器时备份这两个卷。

## Markdown 与 .md 导入

后台「Markdown 导入」支持一次上传多个 `.md` / `.markdown` 文件，解析 YAML frontmatter：

```markdown
---
title: 我的第一篇文章
slug: my-first-post
excerpt: 一句话摘要（可选）
coverImage: /uploads/xxx.png
date: 2026-12-24T10:00:00+08:00
tags: [Java, Spring Boot]
categories: [后端]
draft: false
---

# 正文
```

- `title` 缺省用文件名；`tags` / `categories` 支持数组或逗号分隔字符串。
- `date` 在未来 → 自动设为**定时发布**；`draft: true` → 草稿；`status` 可显式指定 `DRAFT` / `PUBLISHED` / `SCHEDULED`。
- frontmatter 缺失或非法不会中断导入（整篇当作正文，用文件名作标题）。
- 文章列表/编辑页支持一键**导出**为带 frontmatter 的 `.md`。

## 定时发布

- 状态：`DRAFT`（草稿）、`PUBLISHED`（已发布）、`SCHEDULED`（定时）。
- 公开读接口的可见性判断为惰性查询（到点即可见），并有 `@Scheduled` 任务每 30 秒把到期的 `SCHEDULED` 文章置为 `PUBLISHED` 兜底。
- 所有时间在数据库中按 **UTC** 存储，接口输出 ISO 8601（带 `Z`）；后台的时间选择器按浏览器本地时区展示与转换。

## 主要 API

**公开**

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/articles?page=&size=&tag=&category=&q=` | 已发布文章分页列表 |
| GET | `/api/articles/{slug}` | 文章详情（触发阅读计数） |
| GET | `/api/tags`、`/api/categories` | 标签/分类（带文章数） |
| GET | `/api/search?q=` | 搜索 |
| GET | `/api/comments?articleId=` | 已审核评论树 |
| POST | `/api/comments` | 提交评论（待审核；蜜罐 + 限流） |
| GET | `/api/site` | 站点公开设置 |
| GET | `/api/health` | 健康检查 |

**管理（需登录 Cookie / `Authorization: Bearer`）**

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/login` `/logout`；GET `/api/auth/me` | 登录 / 登出 / 当前用户 |
| GET / POST | `/api/admin/articles` | 列表 / 新建 |
| GET / PUT / DELETE | `/api/admin/articles/{id}` | 详情 / 更新 / 删除 |
| POST | `/api/admin/articles/import` | `.md` 导入（JSON：filename + content） |
| GET | `/api/admin/articles/{id}/export` | 导出 `.md` 文件 |
| POST / PUT / DELETE | `/api/admin/tags[...]`、`/api/admin/categories[...]` | 标签/分类 CRUD |
| GET / PATCH / DELETE | `/api/admin/comments[...]` | 评论列表 / 审核 / 删除 |
| GET | `/api/admin/stats` | 仪表盘统计 |
| GET / PUT | `/api/admin/settings` | 站点设置 |
| POST | `/api/admin/upload` | 图片上传（multipart `file`） |

## 测试

```bash
# 后端单元测试（Slug / Excerpt / 时间解析 / Frontmatter / JWT）
cd backend && mvn test

# 前端类型检查与生产构建
cd frontend && npm run typecheck && npm run build

# 端到端冒烟（先启动后端 + 前端 dev；需要本机 Chrome 与 devDependency playwright-core）
cd frontend && npm run smoke
```

`npm run smoke` 会覆盖：暗色切换、未登录跳转、管理员登录、后台新建并发布文章、文章详情渲染（代码高亮 / 标题锚点 / TOC / XSS 消毒）、评论提交与审核、搜索、移动端菜单，并在结束后清理测试数据。Chrome 路径不同时用 `CHROME_PATH=/path/to/chrome npm run smoke` 指定；管理员账号可用 `ADMIN_EMAIL` / `ADMIN_PASSWORD` 覆盖。

> 提示：若 Maven Central 较慢或被限流，可加 `-s ../.mvn/settings.xml` 使用阿里云镜像；`backend` 的 Docker 构建使用官方 Maven 镜像默认源。

## 安全说明

- 管理员密码用 BCrypt 哈希；JWT 存在 httpOnly、SameSite=Lax 的 Cookie 中。
- Markdown 在前端服务端用 `markdown-it` 渲染后，经 `sanitize-html` 白名单消毒；评论以纯文本展示，不用 `v-html`。
- 评论有限流（每 IP 每分钟 5 条）与蜜罐字段；上传仅允许 `jpg/jpeg/png/gif/webp`，最大 10MB。
- 生产环境请：替换 `JWT_SECRET`、设置强 `ADMIN_PASSWORD`、开启 `COOKIE_SECURE=true`、仅通过 HTTPS 暴露。
