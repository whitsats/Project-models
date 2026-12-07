# 03 - 工程部署、排错与全栈串联（Gate 1 冻结：M15，1 讲 / 5%）

| 编号 | 文件名 | 讲次 | 核心逻辑重点 | 关联底座 | 状态 |
| --- | --- | --- | --- | --- | --- |
| `M15` | `M15-docker-deploy-troubleshooting.md` | 1 讲 | Docker Compose 起本地中间件（healthcheck + 命名卷 + 端口错开）、Nginx 反代与 SSE 缓冲坑（`proxy_buffering off` / `X-Accel-Buffering: no`）、看日志 + `traceId` 定位慢查询/死锁/上游超时三类故障（不展开 K8s 实操） | `demos/infra/` | ✅ 已定稿（`Gate 3D` 通过） |
