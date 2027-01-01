# 小饭谱

小饭谱是一款面向个人和家庭的家常菜应用。它根据冰箱里的食材推荐今天能做的菜，也能按一周的菜单算出还缺哪些食材。

**[下载小饭谱 1.3 APK](https://github.com/ChanYuxu/xiaofanpu/releases/download/v1.3/XiaoFanPu-1.3.apk)** · [版本说明与校验值](https://github.com/ChanYuxu/xiaofanpu/releases/tag/v1.3) · Android 8.0 及以上

## 安装与使用

1. 在安卓手机上下载并打开 APK，按系统提示完成安装。仅在确认下载来源后允许安装。
2. 打开应用即可查看今日菜单，无需登录或部署后端。点菜名查看做法，点圆圈记录已做，再点一次可撤销。
3. 在「冰箱」录入食材，在「我的」查看下厨统计和调整每日提醒。需要提醒时，请允许应用发送通知。

升级时，只有包名和签名一致的版本才能直接覆盖安装。自行编译的 APK 可能与下载版签名不同，请勿为解决签名冲突直接卸载，以免丢失本机数据。

## 主要功能

- **今日菜单**：每天推荐一荤、一素、一汤。菜单可以自由增减或替换，当天的调整会保留。
- **家常菜谱**：收录 85 道家常菜，提供两人份食材用量、调味料、烹饪步骤和小贴士，支持分类浏览、搜索和收藏。
- **冰箱管理**：记录食材余量和优先使用日期，区分主料充足、缺少食材和用量待确认的菜品。
- **周计划与采购**：按天安排菜品，汇总下周所需食材，扣除已有库存后生成可分享的采购清单。
- **下厨统计**：按周、月、年或全部记录查看下厨天数、荤素汤比例、常做菜品和常用食材。周趋势图和月度热力日历可以回看每天做过的菜。
- **菜谱与采购提醒**：每日菜谱提醒支持自定义时间和通知方式，每周日中午提醒采购下周食材。

## 平台与数据

小饭谱以原生 Android 应用为主，另有微信小程序版本。Android 端默认在本机保存数据，支持 CSV 导出，也可通过 Cloudflare Workers 和 D1 同步下厨记录。冰箱库存、收藏和自选照片仅保存在本机。

## 从源码构建 APK

直接使用上方安装包的用户可以跳过本节。

用 Android Studio 打开 [android-app](android-app/) 目录，在 SDK Manager 中安装 Android SDK Platform 36.1 和 Build-Tools 36.1.0。项目使用 Gradle Wrapper，Gradle 守护进程配置为 JDK 21。等待同步完成后，选择真机或模拟器运行 `app`。

也可以从项目根目录执行以下命令生成可安装的调试包。

**Windows PowerShell**

```powershell
cd android-app
.\gradlew.bat assembleDebug
```

**macOS / Linux**

```bash
cd android-app
./gradlew assembleDebug
```

输出文件：`android-app/app/build/outputs/apk/debug/app-debug.apk`。如需生成自己签名的发布包，可在 Android Studio 的 **Build → Generate Signed Bundle / APK** 中选择 **APK**，使用自己的签名密钥构建 `release` 版本。

## 可选：部署云同步

本地菜单、库存、提醒和统计无需联网。跨设备同步下厨记录时，可部署 [Cloudflare Workers 和 D1 后端](cloudflare/)。每个后端实例共享一份下厨记录，适合个人或家庭使用。

1. 准备 Node.js、npm 和 Cloudflare 账号。从项目根目录进入 `cloudflare`，依次运行 `npm install` 和 `npx wrangler login`。
2. 运行 `npm run d1:create`，将返回的数据库 ID 填入本地 `cloudflare/wrangler.toml` 的 `database_id`。
3. 运行 `npm run d1:migrate:remote` 初始化数据库，再运行 `npm run deploy` 部署 Worker，记下输出的 HTTPS 地址。
4. 运行 `npx wrangler secret put API_TOKEN`，按提示输入自行生成的随机密钥。这里使用的是应用与后端共享的密钥，不是 Cloudflare 账号的 API 令牌。
5. 在应用的「我的 → 账号与同步 → Cloudflare 配置」中填入 Worker 地址和同一个密钥，点击「保存配置并刷新」。

详细配置和接口测试见 [Android 与 Cloudflare 部署指南](docs/android-cloudflare.md)。

## 可选：微信小程序

在微信开发者工具中导入包含 [project.config.json](project.config.json) 的项目根目录。预览可使用测试 AppID；接入自己的云环境时，在本地填写 AppID 和 [小程序配置](miniprogram/config/index.js) 中的云环境 ID、订阅消息模板 ID。微信测试号的每日推送另见[配置说明](docs/wechat-test-account.md)。

## 开源许可

原创代码采用 [MIT 许可证](LICENSE)。菜品照片中部分为同类菜品示意图，详见[图片来源与许可](docs/image-sources.md)。[Lucide 图标](android-app/app/src/main/assets/lucide-license.txt)和 [Gradle Wrapper](https://github.com/gradle/gradle/blob/master/LICENSE) 沿用各自的许可。
