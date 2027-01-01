# 上传到 GitHub

这个目录已经按 GitHub 项目整理好，源码根目录是当前文件所在项目的上一级目录。

## 推荐上传方式

1. 在 GitHub 新建一个空仓库，例如 `xiaofanpu`。
2. 使用 GitHub Desktop：选择 `File -> Add local repository`，添加本项目目录，然后发布到 GitHub。
3. 或使用命令行：

```bash
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin https://github.com/YOUR_NAME/xiaofanpu.git
git push -u origin main
```

## 不要提交的内容

`.gitignore` 已经排除了这些本机或构建文件：

- `android-app/local.properties`
- `android-app/.idea/`
- `android-app/.gradle/`
- `android-app/**/build/`
- `android-app/install-apk/` 和 `android-app/安装包/`
- `cloudflare/.dev.vars`
- `*.apk` 和 `*.aab`

如果要分发 APK，建议在 GitHub 的 `Releases` 页面上传，不要作为源码提交。

## GitHub Actions

[两个工作流模板](workflows/)默认不执行。要启用其中一个，将对应文件复制到仓库的 `.github/workflows/` 目录并提交：

- `Daily Recipe WeChat Push`：按需启用，配置 README 中的 Secrets 和 `ENABLE_WECHAT_PUSH` 后，按北京时间每天 08:00 通过微信接口测试号推送菜谱。
- `Android Debug APK`：Android 源码变更时自动构建 debug APK，并作为 Actions Artifact 提供下载。
