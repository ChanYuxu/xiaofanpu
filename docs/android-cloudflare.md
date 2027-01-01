# Android + Cloudflare D1 自用方案

这个方案把提醒、记录和统计拆开：

- Android App：每天 08:00 本地通知；点击「今天做了」。
- Cloudflare Worker：提供 HTTPS API。
- Cloudflare D1：保存做菜记录和统计数据。

## 费用判断

按 2026-06-17 查到的 Cloudflare 官方文档，Workers Free 有每日请求额度，D1 Free 有每日读写行数和总存储额度。这个项目每天只会产生几次 API 请求和一两条做菜记录，个人自用通常会落在免费额度内。

官方页面：

- [Cloudflare Workers Pricing](https://developers.cloudflare.com/workers/platform/pricing/)
- [Cloudflare D1 Pricing](https://developers.cloudflare.com/d1/platform/pricing/)

## 1. 部署 Cloudflare 后端

进入 Cloudflare 子项目：

```bash
cd cloudflare
npm install
npm run d1:create
```

`wrangler d1 create xiaofanpu` 会输出一个 `database_id`。把它填入 `cloudflare/wrangler.toml`，仅在本地使用，提交前将该字段恢复为占位符：

```toml
[[d1_databases]]
binding = "DB"
database_name = "xiaofanpu"
database_id = "这里换成真实 database_id"
```

创建 API token。它用于访问做饭记录和统计信息，不要公开。未设置时相关接口会返回 503；设置后未携带匹配凭据的请求会返回 401。一个部署仅适合同一个人或共享同一份记录的家庭，不提供多用户隔离。

```bash
npx wrangler secret put API_TOKEN
```

执行 D1 migration：

```bash
npm run d1:migrate:remote
```

部署 Worker：

```bash
npm run deploy
```

部署后会得到一个地址，类似：

```text
https://xiaofanpu-api.your-name.workers.dev
```

## 2. 测试 API

```bash
curl https://xiaofanpu-api.your-name.workers.dev/health
curl https://xiaofanpu-api.your-name.workers.dev/api/today
```

写入记录需要 Authorization：

```bash
curl -X POST https://xiaofanpu-api.your-name.workers.dev/api/cook-logs \
  -H "Authorization: Bearer 你的_API_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"recipeId":"tomato-egg","recipeName":"番茄炒蛋"}'
```

查看统计：

```bash
curl https://xiaofanpu-api.your-name.workers.dev/api/stats \
  -H "Authorization: Bearer 你的_API_TOKEN"
```

## 3. 打开 Android App

用 Android Studio 打开 `android-app/`。

首次打开后：

1. 允许通知权限。
2. 在「Cloudflare 配置」里填 Worker 地址。
3. 填 API token。
4. 点击「保存配置并刷新」。

之后 App 会：

- 每天 08:00 本地通知推荐菜。
- 点击「今天做了」写入 Cloudflare D1。
- 点击「刷新统计」读取频率排行。

## 4. 为什么不用云端推送

Android 的系统远程推送一般走 FCM。Cloudflare Cron 可以定时运行代码，但不能直接把通知送到 Android 通知栏。对个人自用来说，本地通知更稳定、更简单，也不依赖 Google 推送服务。

## 5. 数据表

`recipes` 保存菜谱。

`cook_logs` 保存做菜记录：

```text
id
date
recipe_id
recipe_name
status
source
created_at
```

同一天同一道菜默认只记一次。
