# 01 - 传统 Java 后端主线讲义（Gate 1 冻结：M1–M7，9 讲 / 45%）

所有模块严格基于 [`templates/module-template.md`](../templates/module-template.md) 编写，遵守“讲逻辑为主、必配架构与流转图解、仅留 15~40 行关键代码、T1/T2 讲透 + T3 源码收口”。

| 编号 | 文件名 | 讲次 | 核心逻辑重点 | 关联 Demo | 状态 |
| --- | --- | --- | --- | --- | --- |
| `M1` | `M1-engineering-foundation.md` | 1 讲 | Spring Boot 3+JDK21 分层边界、DTO/VO/Entity、全局异常与 TraceId 日志 | `D1` | ✅ 已定稿（Gate 3A 通过） |
| `M2` | `M2-auth-data-permission.md` | 2 讲 | 认证(JWT/Session) vs RBAC 鉴权 vs 行级数据权限三层 + 关键操作审计留痕 | `D1` | ✅ 已定稿（Gate 3A 通过） |
| `M3` | `M3-state-machine-workflow.md` | 1 讲 | 状态转移表驱动、非法流转/重复提交/超时处理、自建状态表 vs BPMN 选型边界 | `D1` | ✅ 已定稿（Gate 3A 通过） |
| `M4` | `M4-inventory-concurrency.md` | 1 讲 | Redis 预扣 + DB 条件更新/乐观锁 + 失败回补对账、超卖本质与锁边界 | `D2` | ✅ 已定稿（Gate 2 通过） |
| `M5` | `M5-idempotency-mq-async.md` | 2 讲 | 幂等键/去重表、MQ 可能重投+消费幂等只生效一次（Confirm/手动 Ack/死信）、K1 T+1 差异对账与耗时任务状态机 | `D3` | ✅ 已定稿（Gate 3B 通过） |
| `M6` | `M6-redis-cache-consistency.md` | 1 讲 | 缓存三件套（穿透/击穿/雪崩）、双写一致性脏读窗口、热点 Key 处理 | `D4` | ✅ 已定稿（Gate 3B 通过） |
| `M7` | `M7-sql-optimization-export.md` | 1 讲 | 执行计划、索引失效、百万行深分页(keyset)、预聚合与流式异步导出防 OOM | `D5` | ✅ 已定稿（Gate 3B 通过） |
| `M17` | `M17-multi-tenant-saas.md` | 选修 | 字段/Schema/独立库三档隔离与租户上下文透传陷阱（不占 20 讲主课时） | — | 选修待定 |
