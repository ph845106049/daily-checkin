# Alive 每日签到与安全守护

Alive 提供每日签到、失联预警和守护人反馈。仓库包含 [Android 原生应用](alive-android/README.md)、[iOS 原生应用](alive-ios/README.md)、[Spring Boot 后端及守护人页面](alive-backend/README.md) 和 [Vue 管理后台](alive-admin-web/README.md)。

**当前是可联调的 MVP。短信与推送仍为日志模拟，守护人绑定确认尚未接入真实验证码。请勿将它用作紧急救援或唯一的安全保障。**

## 手机端

两端支持简体中文、日本語、English。可在登录前选语言，或登录后在设置中切换，账号语言由后端同步。守护人反馈页提供三语独立选择。管理员后台界面目前为中文。

- Android 8.0 及以上版本可以在 Windows 双击 `build-android.cmd` 构建调试包，或在 Android Studio 打开 `alive-android`。
- iOS 17 及以上版本在 Mac 上用 Xcode 打开 `alive-ios/Alive.xcodeproj`，选择 Alive 模拟器运行，真机需要自行签名。
- 两端 Debug 版可点“先体验一下”，用不联网的临时数据体验。登录真实账号需使用新版后端。Android 模拟器默认连接 `http://10.0.2.2:8080`，iOS 模拟器默认连接 `http://localhost:8080`。可从登录页修改服务器地址，真机使用受信任的 HTTPS 服务。
- 手机上可通过设置开启本机提醒，跨设备签到后需在本机刷新。最近 30 次签到、守护人和账号语言通过 API 同步。应用没有接入生产短信或远程推送。

移动端持续集成配置见 [mobile.yml](.github/workflows/mobile.yml)。

## Windows 快速体验

使用 JDK 21 和 Node.js 24。项目自带 Maven Wrapper。启动脚本优先使用仓库下的 `.tools\jdk-21`，也支持系统的 `JAVA_HOME` 或 PATH。首次构建需要联网下载依赖。

```powershell
.\start-local.cmd --demo
```

也可直接双击 `start-demo.cmd`，启动完成后自动打开演示工作台。

1. 使用终端显示的工作台地址（默认 [本地工作台](http://127.0.0.1:5173)），用 `admin` 和终端显示的临时密码登录。
2. 在终端打开演示守护人链接。先选择“无法联系”，刷新管理端查看待处理事件，再选择“已确认安全”，检查事件状态和通知反馈时间。
3. 回到工作台，执行失联预警扫描，再执行通知分发。演示用户林小满没有守护人，系统会生成管理员兜底任务。可进入详情人工关闭。
4. 回到终端按回车停止，H2 内存数据随之清空。

双击 `start-local.cmd` 或不加 `--demo` 可启动空白环境。脚本仅在回环地址监听，默认使用 8080 和 5173 端口。端口已占用时会顺延，请以终端输出为准。演示数据包含虚构的近七日历史事件和两名用于触发、反馈的示例用户，临时凭据只用于本地运行。更新依赖锁文件后，在前端目录重新执行 `npm ci`。

## 业务规则

- 按用户时区的自然日签到，每天一次。默认地区为上海，提醒时段为当地 10 点和 20 点。默认每人最多 3 名待确认或已绑定守护人。
- 漏签扫描默认每天按服务器时间 21 点执行。按用户当地日期与上次签到日的间隔计算漏签天数，未签到过则从注册日计算。默认阈值为 3 天。
- 扫描只创建通知任务。优先通知已绑定守护人，无人可用时交给管理员。已确认安全或人工关闭的事件不会被迟到的反馈重新打开。
- 守护人链接默认有效 7 天。解绑会撤销对应的旧链接。每条通知记录首次查看和最近一次有效反馈，详情页显示脱敏接收人。

## 构建与验证

从仓库根目录运行，确保 JDK 21 和 Node.js 24 在 PATH 中。macOS / Linux 用 `sh mvnw` 代替 `.\mvnw.cmd`。

```powershell
cd alive-backend
.\mvnw.cmd -B -ntp verify
cd ..\alive-admin-web
npm ci
npm test
npm run build
npx playwright install chromium
npm run test:e2e
```

已安装 Google Chrome 时，可以用 `$env:PLAYWRIGHT_CHANNEL = 'chrome'` 代替下载 Chromium。浏览器测试启动独立的 H2 后端和前端预览，使用 18081、15173 端口。CI 配置见 [check.yml](.github/workflows/check.yml)，另有 MySQL 8.4 回归步骤。

## 部署前检查

- [后端配置与接口](alive-backend/README.md) 包含新的管理员初始化、JWT 密钥、MySQL TLS、迁移与通知链接设置。已有管理员不会被启动参数重置，请轮换旧凭据。
- [管理端配置](alive-admin-web/README.md) 说明 API 代理、浏览器路由与登录状态。后端默认仅监听本机。
- 上线前需接入实际发送与接收方验证、配置监控告警、访问限流、数据库备份和日志脱敏，并完成端到端送达验证。

历史资料见 [产品需求](PRD_v1.0.md)、[系统设计](设计文档_V1.0.md) 和 [高级版 PRD](Alive_PRD_V1_Advanced.docx)。
