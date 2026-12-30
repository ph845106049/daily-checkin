# Alive Android

原生 Kotlin 与 Jetpack Compose 应用。支持 Android 8.0（API 26）及以上版本，包含简体中文、日本語和 English 三种本地语言资源，不需要下载语言包。首次使用按设备首选语言顺序匹配，未匹配时默认英语。

## 安装体验

安装 Debug APK，打开后在登录页右上角选择语言。点击“先体验一下”即可操作离线示例。Mika 的账号包含 5 天签到和 1 名守护人。演示数据仅放在内存，不发送请求，不开启通知，退出时清除体验数据并恢复偏好。Release 不显示体验入口。

## 连接后端

1. 运行仓库根目录的 `start-local.cmd`，或按[后端说明](../alive-backend/README.md)启动最新版。请使用终端输出的后端端口。H2 模式下重启后端会清空账号和记录。
2. Android Studio 模拟器在登录页“服务器地址”填写 `http://10.0.2.2:8080`。如果后端监听 8081，则将 8080 换成 8081。
3. 真机使用手机可访问的可信 HTTPS 服务。只填源地址，例如 `https://api.example.org`，客户端自动追加 `/api/v1/app`。调试时也可在已授权的 USB 开发设备执行 `adb reverse tcp:8080 tcp:8080`，然后填写 `http://127.0.0.1:8080`。结束执行 `adb reverse --remove tcp:8080`。Debug 仅允许回环及模拟器宿主地址使用 HTTP，Release 要求 HTTPS。
4. 用手机号、昵称、密码注册个人账号。管理员凭据无法登录。注册会记住设备时区和所选语言。登录后使用账号偏好，在“设置 → 界面语言”切换并同步至服务器。访问令牌与对应服务器一同加密保存，密钥由 Android Keystore 管理，不存储密码。退出清除本机会话和提醒。

## 日常使用

- 在“今日”签到，可选填 500 字符以内的留言。签到后背景从星夜转为晨光。七天概览和最近 30 次记录按账号时区展示。
- 守护人页面可以添加、模拟确认和移除联系人。模拟确认会更新数据库绑定关系，未接入短信验证码，不能验证对方身份。短信和远程推送仍为模拟发送。
- 本机提醒默认关闭，在设置中主动开启。按后端返回的提醒时间和账号时区安排非精确通知。已签到或已同步当天记录后，跳过当天剩余提醒。跨设备签到后需回到前台或点击刷新。系统省电或通知权限会影响送达。应用不提供紧急救援。

## 构建与测试

使用 JDK 21、Android SDK Platform 35、Build Tools 35.0.0 和自带 Gradle Wrapper。在 Android Studio 中打开本目录，或从仓库根目录双击 `build-android.cmd`。脚本优先使用本机 `.tools` 下已有工具，其他环境使用标准环境变量和 Android Studio 配置。

```powershell
cd alive-android
.\gradlew.bat assembleDebug assembleRelease lintDebug testDebugUnitTest
```

调试包在 `app/build/outputs/apk/debug/app-debug.apk`。Release 生成未签名文件，需使用自己的发布密钥签名。界面测试使用 Robolectric 和 Compose，截图位于 `app/build/reports/phone`。

在仓库根目录运行以下命令可验证真实 HTTP 调用。需要 Node.js 24、JDK 21 和上述 Android SDK 配置。

```powershell
cd alive-backend
.\mvnw.cmd -DskipTests package
cd ..
node alive-android/scripts/integration.mjs
```

脚本使用独立 H2 和随机回环端口，执行三语注册、登录、语言持久化、签到、守护人和错误映射用例，结束时停止测试服务。单独运行 Gradle 测试时如未设置 `ALIVE_TEST_ORIGIN` 会跳过 3 个需服务的用例。请勿将此变量指向含真实数据的服务。
