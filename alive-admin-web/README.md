# Alive Admin Web

Alive 管理后台前端，基于 `Vue 3 + Vite + TypeScript + Element Plus`。

## 已实现

- 管理员登录页
- JWT 登录态持久化
- 调度总览页
- 预警事件列表页
- 事件详情页
- 手动触发签到提醒扫描、失联预警扫描、通知分发

## 本地启动

```powershell
npm install
npm run dev
```

默认通过 Vite 代理把 `/api` 转发到 `http://localhost:8080`。如需修改，请复制 `.env.example` 为 `.env.local` 后调整：

```dotenv
VITE_API_BASE=/api/v1
VITE_PROXY_TARGET=http://localhost:8080
```
