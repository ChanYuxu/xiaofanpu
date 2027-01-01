# 公众号接口测试号免费推送配置

这个方案用于个人自用：不用认证小程序，也不用部署云函数。每天由 GitHub Actions 定时运行脚本，通过微信公众平台接口测试号给你自己发模板消息。

## 1. 申请测试号

打开微信公众平台接口测试号页面：

https://mp.weixin.qq.com/debug/cgi-bin/sandbox?t=sandbox/login

扫码登录后记录：

- `appID`
- `appsecret`

页面里会有测试号二维码。用你自己的微信扫码关注，关注后页面会显示你的 `openid`。

## 2. 添加测试模板

在测试号页面找到「模板消息接口」或「新增测试模板」，添加下面的模板内容：

```text
{{first.DATA}}
菜名：{{recipe.DATA}}
用时：{{cookTime.DATA}}
难度：{{difficulty.DATA}}
简介：{{summary.DATA}}
小贴士：{{tip.DATA}}
{{remark.DATA}}
```

保存后记录模板 ID。

## 3. 配置 GitHub Secrets

把项目推到 GitHub 后，进入仓库：

`Settings -> Secrets and variables -> Actions -> New repository secret`

添加这些 Secrets：

```text
WECHAT_TEST_APP_ID=测试号 appID
WECHAT_TEST_APP_SECRET=测试号 appsecret
WECHAT_TEST_OPENIDS=你的 openid
WECHAT_TEST_TEMPLATE_ID=测试模板 ID
```

可选：

```text
WECHAT_TARGET_URL=点击模板消息后打开的网页地址
```

如果只发给你自己，`WECHAT_TEST_OPENIDS` 填一个 openid 即可。多个接收人用英文逗号分隔。

## 4. 定时规则

先将 [daily-recipe.yml](workflows/daily-recipe.yml) 放到 `.github/workflows/` 并提交。定时发送默认关闭。填好 Secrets 后，在 GitHub Actions 仓库 Variables 中新建 `ENABLE_WECHAT_PUSH` 并设为 `true`，启用 `.github/workflows/daily-recipe.yml` 的每天北京时间 08:00 推送：

```yaml
schedule:
  - cron: '0 0 * * *'
```

GitHub Actions 的 cron 使用 UTC 时间，所以 `0 0 * * *` 对应北京时间 08:00。

也可以进入 GitHub 仓库的 `Actions -> Daily Recipe WeChat Push -> Run workflow` 手动触发测试。

## 5. 本地预览

本地无需密钥即可看当天会发什么：

```bash
node scripts/send-wechat-test-message.js --dry-run
```

真实发送需要先设置环境变量：

```bash
export WECHAT_TEST_APP_ID='你的 appID'
export WECHAT_TEST_APP_SECRET='你的 appsecret'
export WECHAT_TEST_OPENIDS='你的 openid'
export WECHAT_TEST_TEMPLATE_ID='模板 ID'
node scripts/send-wechat-test-message.js
```

## 注意

- 这是测试号方案，适合个人自用，不适合正式产品运营。
- 模板消息会进入微信消息里，但它不是小程序订阅消息。
- 不要把 `appsecret`、`openid`、模板 ID 写进代码或提交到 Git。
