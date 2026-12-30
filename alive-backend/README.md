# Alive Backend

Java 21、Spring Boot 3.5、JPA、Flyway。默认使用 H2 内存数据库，不依赖本机 Redis。守护人反馈页由 Spring Boot 直接提供。

## 本地开发

从本目录运行。完整前后端体验见[根目录快速启动](../README.md)。

```powershell
$env:ALIVE_ADMIN_PASSWORD = [Guid]::NewGuid().ToString("N")
$env:ALIVE_ADMIN_PASSWORD  # 仅在自己的本地终端查看
.\mvnw.cmd spring-boot:run
```

默认地址为 `http://127.0.0.1:8080`。检查 `/api/v1/app/health` 和 `/actuator/health`，H2 控制台和公共指标端点默认关闭。未设置密码时跳过管理员初始化。管理员用户名默认 `admin`，可通过 `ALIVE_ADMIN_USERNAME` 更改。初始密码至少 12 个字符且最长 72 个 UTF-8 字节。已存在的账号不会重置。

## MySQL 8

先创建独立的 UTF-8 数据库。首次升级前备份并在测试环境验证 Flyway 迁移。V5 添加任务去重与扫描索引，V6 添加事件排序索引，V7 添加查看与反馈字段，V8 添加趋势与失败通知统计索引。旧通知的首次查看和反馈时间可能为空。

由环境或密钥管理服务注入下表参数，再运行 `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"`。

| 环境变量 | 用途 |
| --- | --- |
| ALIVE_MYSQL_HOST、ALIVE_MYSQL_PORT、ALIVE_MYSQL_DB | 默认 localhost、3306、alive |
| ALIVE_MYSQL_USERNAME、ALIVE_MYSQL_PASSWORD | 必填。使用专用数据库账号，启动迁移需相应 DDL 权限 |
| ALIVE_MYSQL_SSL_MODE | 默认 VERIFY_IDENTITY，配置可信 CA 和匹配证书的主机名 |
| ALIVE_JWT_SECRET | MySQL 模式必填。至少 32 字符，使用安全随机值，多实例保持一致。默认 H2 每次启动生成新密钥 |
| ALIVE_ADMIN_PASSWORD | 仅初始化管理员时提供。升级已有部署时应单独轮换旧管理员密码及签名密钥 |
| ALIVE_BIND_ADDRESS、ALIVE_SERVER_PORT | 默认 127.0.0.1、8080 |
| ALIVE_OPEN_EVENT_BASE_URL | 反馈页面前缀。部署时显式指定可访问的 HTTPS 地址，例如 `https://alive.example.org/feedback/index.html#`，保留末尾井号 |
| ALIVE_OPEN_EVENT_TTL_HOURS | 默认 168 小时。从发送时间计算，尚未发送时从创建时间计算 |

不要提交真实凭据。部署时使用一致的 JVM 时区，保证历史时间显示与定时任务调度一致。更换签名密钥后，旧会话会失效。

## 已开放接口

- `GET /api/v1/app/health`
- `POST /api/v1/app/auth/register`
- `POST /api/v1/app/auth/login/password`
- `POST /api/v1/admin/auth/login`
- `GET /api/v1/app/home`
- `POST /api/v1/app/checkins`
- `GET /api/v1/app/checkins`
- `GET /api/v1/app/guardians`
- `POST /api/v1/app/guardians`
- `POST /api/v1/app/guardians/{guardianId}/confirm`
- `DELETE /api/v1/app/guardians/{guardianId}`
- `PUT /api/v1/app/settings/language`
- `GET /api/v1/admin/events/page`
- `GET /api/v1/admin/events/stats`
- `GET /api/v1/admin/events`（保留旧版数组响应）
- `GET /api/v1/admin/events/{eventId}`
- `POST /api/v1/admin/events/{eventId}/close`
- `POST /api/v1/admin/jobs/checkin-reminder-scan`
- `POST /api/v1/admin/jobs/missed-checkin-scan`
- `POST /api/v1/admin/jobs/notification-dispatch`
- `GET /api/v1/open/events/{accessToken}`
- `POST /api/v1/open/events/{accessToken}/safe-confirm`
- `POST /api/v1/open/events/{accessToken}/unreachable`

App 接口除健康检查与登录注册外都需要：

```http
Authorization: Bearer <accessToken>
```

后台接口除登录外都需要：

```http
Authorization: Bearer <accessToken>
```

开放接口 `/api/v1/open/**` 不需要登录，依赖通知任务里的 `accessToken` 访问。

## Android 与 iOS 客户端

注册时可传 `languageCode` 和 `timezone`，默认分别为 `zh-CN` 和 `Asia/Shanghai`。支持简体中文 `zh-CN`、日语 `ja-JP` 和英语 `en-US`。语言代码不区分大小写，响应使用标准写法。账号时区采用 IANA 名称，例如 `Asia/Tokyo`。语言和时区独立，切换语言不会改变签到日期。

登录后可向 `PUT /api/v1/app/settings/language` 提交 `{"languageCode":"ja-JP"}`。设置会随账号保留，新建的签到提醒和失联预警任务使用该语言。已入队的任务保留创建时的语言。不支持的语言返回 HTTP 400 和 `I18N_001`，无效时区返回 HTTP 400 和 `I18N_002`。

客户端从 `GET /api/v1/app/home` 的 `data` 读取以下字段，按账号时区计算日期和本地提醒。

| 字段 | 默认值或类型 | 含义 |
| --- | --- | --- |
| `today`、`checkedInToday` | 日期字符串、布尔值 | 用户当地日期和当天签到状态 |
| `reminderHours` | `[10,20]` | 每天提醒的整点小时，范围 0–23，升序且不重复。由 `alive.reminder.hours` 控制 |
| `missedDaysThreshold` | `3` | 触发预警的连续未签到天数，由 `alive.alert.threshold-days` 控制 |
| `guardianLimit` | `3` | 守护人上限，由 `alive.guardian.max-bindings` 控制。待验证和已绑定关系均占用名额 |
| `recentCheckins` | 数组 | 按签到日期倒序排列，最多 30 条。与 `GET /api/v1/app/checkins` 一致 |

签到历史仅包含有签到记录的日期。展示近 7 天时，从 `today` 起倒推 6 个自然日，按 `checkinDate` 匹配。管理后台和守护人反馈页仍只提供最多 5 条记录，反馈页不返回签到留言。

## 事件和通知

- `GET /api/v1/admin/events/page?page=1&size=20&status=ACTIVE&keyword=...` 返回 `items` 和 `total`。每页 1–100 条，按创建时间和 ID 降序。关键词最长 64 字符，支持昵称、脱敏手机号、精确用户或事件 ID。状态可为空、具体状态或 ACTIVE。
- `GET /api/v1/admin/events/stats` 返回累计事件与预警通知数。trend 包含截至服务器今天的七个日期，按预警日期汇总总数与当前待处理数，缺失日期补零。failedNotifications 只统计当前状态为 FAILED 的预警通知。待处理包含 PENDING_TRIGGER、TRIGGERED、NOTIFIED、UNREACHABLE。UNREACHABLE 已计入待处理，避免重复相加。
- 每 10 分钟扫描一次本地提醒时段，每天服务器时间 21 点扫描漏签。按用户 ID 分批，每批 200 人，分批提交。用户当天已处理的预警不会因再次扫描而立即重建。
- 每 5 分钟分发通知，默认每批 50 条，累计失败 3 次后停止重试。NOTIFIED 仅表示已创建通知任务。SENT 表示日志模拟成功，CANCELLED 表示发送时已不适用。派发前重新检查签到、守护关系和事件状态。解绑导致全部任务取消时会重新选择收件人。
- 每条通知保留首次访问时间和最近一次有效反馈。链接使用 `/feedback/index.html#/<token>`，页面通过同源开放接口查询和反馈。令牌等同访问凭据，不应被其他人获取。反向代理需避免记录开放接口的完整路径。
- 实际短信和推送需实现 `NotificationSender`，接入网关时应使用稳定的任务 ID 做发送幂等、设置超时并验证送达回执。当前日志发送器不输出正文、手机号或链接。

## 自动测试

`.\mvnw.cmd -B -ntp verify` 默认用 H2，测试禁用自动调度。MySQL 测试仅连接 127.0.0.1 上的专用库 `alive_test`，用户也为 `alive_test`。设置 `ALIVE_TEST_MYSQL_PORT` 和 `ALIVE_TEST_MYSQL_PASSWORD` 后执行同一命令。**测试会清空测试库中的业务表，必须使用一次性数据库。** 可参考 [CI 配置](../.github/workflows/check.yml)。
