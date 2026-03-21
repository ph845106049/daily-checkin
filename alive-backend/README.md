# Alive Backend

Alive 后端 MVP，基于 `Java 21 + Spring Boot 3.5.x`。

## 已实现

- Spring Boot 后端骨架
- H2 默认开发环境
- MySQL 独立配置文件
- Flyway 初始化脚本
- 用户注册与密码登录
- 管理员登录与 JWT 鉴权
- 用户登录与 App JWT 鉴权
- 首页摘要接口
- 每日签到接口
- 守护人新增、确认、解除接口
- 本地时间签到提醒扫描
- 失联预警扫描与通知任务落库
- 守护人开放通知详情与反馈接口
- 通知模板渲染、日志型发送器与分发任务
- 后台事件列表、详情、关闭接口
- 语言设置接口
- 健康检查接口

## 目录

- `src/main/java/com/alive/backend/controller`：接口层
- `src/main/java/com/alive/backend/service`：应用服务层
- `src/main/java/com/alive/backend/domain`：实体与仓储
- `src/main/resources/db/migration`：Flyway 脚本

## 启动方式

使用 Maven：

```powershell
F:\apache-maven-3.9.14-bin\apache-maven-3.9.14\bin\mvn.cmd spring-boot:run
```

使用 Maven Wrapper：

```powershell
.\mvnw.cmd spring-boot:run
```

默认使用 H2 内存数据库，可直接启动。

默认管理员账号：

- 用户名：`admin`
- 密码：`Admin123!`

默认通知发送器为日志发送器，发送内容会输出到应用日志。

## MySQL 启动

```powershell
set ALIVE_MYSQL_HOST=localhost
set ALIVE_MYSQL_PORT=3306
set ALIVE_MYSQL_DB=alive
set ALIVE_MYSQL_USERNAME=root
set ALIVE_MYSQL_PASSWORD=your_password
set ALIVE_OPEN_EVENT_BASE_URL=http://localhost:8080/api/v1/open/events
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mysql
```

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
- `GET /api/v1/admin/events`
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

## 通知分发说明

- 日常签到提醒由 `POST /api/v1/admin/jobs/checkin-reminder-scan` 手动触发，定时任务由 `alive.jobs.checkin-reminder-scan-cron` 控制。
- 默认提醒时点由 `alive.reminder.hours` 配置，当前为用户本地时间 `10:00` 与 `20:00`。
- 预警扫描只负责创建通知任务，不会直接发送。
- `POST /api/v1/admin/jobs/notification-dispatch` 可手动触发待发送通知分发。
- 定时任务由 `alive.jobs.notification-dispatch-cron` 控制，默认每 5 分钟执行一次。
- 开放链接前缀由 `alive.notification.open-event-base-url` 配置，建议在联调环境显式设置为可访问地址。
