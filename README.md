# 小饭谱

小饭谱是一个家常菜推荐和做饭记录项目，包含原生 Android App、微信小程序备用端，以及 Cloudflare Worker + D1 后端。它适合个人或家庭自用：每天推送合理搭配的菜谱，记录做饭历史，并根据已有食材和下周菜单给采购建议。

## 主要功能

- 今日推送：默认显示 3 道菜，按荤菜、素菜、汤菜搭配。
- 菜品操作：每道菜可查看详情、打勾记录已做、取消勾选、删除或替换。
- Android 1.3：85 道家常菜分别提供两人份用量、调味料、步骤和提示；菜单支持搜索、分类、收藏和本地换图。
- 冰箱：逐项或批量录入余量、购入日期和优先使用日。批量录入示例：鸡蛋6个、番茄2个、猪肉500克。更新已有食材会替换余量，不做累加。
- 食材推荐：只匹配主料，已知不足的只列入缺料页；缺数量或单位不可直接换算时标为待核量。做饭时可只记录或确认扣减，撤销时按实际扣量退回。
- 下周采购：按下周一至周日的菜单合并主料、扣除已知库存，清单支持分享、购买入库和撤销。
- 周计划：按天查看、替换搭配或安排单菜。手动修改的今日菜单优先于周计划，通知与首页共用此规则。
- 下厨统计：在「我的」切换本周、本月、本年和全部，查看下厨天数、荤素汤构成、常做菜品和常用食材。周柱状图与月度热力日历可查看当天做过的菜，年、全部视图可逐级查看月份和日期。统计以本机已有和已同步的做饭记录为准，按北京时间、周一至周日统计。
- 提醒：每日菜谱提醒时间可调，支持普通通知和闹铃式提醒；每周日 12:00 提醒查看采购建议。
- 用户数据导出：本机数据可导出为 CSV。
- 内置真实菜图，部分为同类示意图，详见 [图片来源](docs/image-sources.md)。库存、收藏和自选图片仅保存在设备上，不经 Cloudflare 同步；CSV 导出不包含图片。

## 项目结构

```text
.
├─ android-app/              # 原生 Android App
├─ cloudflare/               # Cloudflare Worker + D1 后端
├─ cloudfunctions/           # 微信云函数备用实现
├─ docs/                     # 配置文档和可选的 GitHub Actions 模板
├─ miniprogram/              # 微信小程序备用端
├─ scripts/                  # 微信测试号定时推送脚本
├─ .env.example              # 微信测试号 Secrets 示例
├─ .gitignore
└─ project.config.json       # 微信开发者工具项目配置
```

## Android App 本地运行

1. 用 Android Studio 打开 `android-app/`。
2. 等 Gradle 同步完成。`android-app/local.properties` 会由 Android Studio 生成，不需要提交到 GitHub。
3. 连接真机或启动模拟器。
4. 运行 `app`，或在命令行构建：

```bash
cd android-app
./gradlew clean assembleDebug testDebugUnitTest lintDebug
```

Windows 下可用：

```powershell
cd android-app
.\gradlew.bat clean assembleDebug testDebugUnitTest lintDebug
```

Debug APK 输出在：

```text
android-app/app/build/outputs/apk/debug/app-debug.apk
```

## Cloudflare 后端

`cloudflare/` 用于保存做菜记录、统计信息和云端同步。配置步骤见：

- [Android + Cloudflare 配置](docs/android-cloudflare.md)
- Android 1.3 会自动翻页获取历史记录。已有的 Worker 需要更新部署后才能同步超过 1,000 条的历史；旧接口仍可使用，本机已有记录不受此限制。

不要把真实 API Token、`.dev.vars` 或生产密钥提交到 GitHub。

## 微信小程序备用端

如果要继续使用微信小程序端：

1. 打开微信开发者工具。
2. 导入本项目根目录。
3. 只预览页面时可以使用测试 AppID。
4. 正式发布前，在 `project.config.json` 或开发者工具设置里填入真实 AppID。

小程序订阅消息和测试号方案见：

- [微信接口测试号推送配置](docs/wechat-test-account.md)

## GitHub Actions

[工作流模板](docs/workflows/)默认不执行。需要自动化时，把选用的 YAML 文件复制到自己仓库的 `.github/workflows/` 并提交。

- `Daily Recipe WeChat Push`：定时发送默认关闭。配置好 Secrets 后，可将仓库 Actions 变量 `ENABLE_WECHAT_PUSH` 设置为 `true`，启用北京时间每天 08:00 的推送。
- `Android Debug APK`：Android 源码变更时自动构建 debug APK，并上传为 Actions Artifact。

微信测试号推送需要在仓库 `Settings -> Secrets and variables -> Actions` 中配置：

```text
WECHAT_TEST_APP_ID
WECHAT_TEST_APP_SECRET
WECHAT_TEST_OPENIDS
WECHAT_TEST_TEMPLATE_ID
WECHAT_TARGET_URL
```

## 隐私和许可

- Android 默认在本机保存记录。可选的 Cloudflare 同步面向单人或家庭共用数据，不带多账号隔离。未设置 `API_TOKEN` 时，后端拒绝访问做饭记录和统计接口。
- 请勿提交真实部署地址、数据库 ID、微信账号配置、导出记录或签名文件。推送预览使用占位符，不显示收件人的 OpenID。
- 项目原创代码以 [MIT](LICENSE) 许可开源。菜品照片按[逐图来源和许可](docs/image-sources.md)使用，另见 [Lucide 图标许可](android-app/app/src/main/assets/lucide-license.txt) 和 [Gradle Wrapper](https://github.com/gradle/gradle/blob/master/LICENSE)。这些第三方素材和组件不适用本项目的 MIT 许可。

## 上传到 GitHub

详细步骤见 [docs/github-upload.md](docs/github-upload.md)。

建议只提交源码、文档和配置示例。APK、构建目录、本机 Android SDK 路径和密钥文件都已在 `.gitignore` 中排除。
