# demos - 单场景可启动微 Demo 演示集（Gate 1 冻结：D1–D10）

本目录存放与冻结讲义一一对应的 **10 个小而精、可独立启动、自带直观演示**的微 Demo（Java 8 + Python 2）。

## 目录结构

```text
demos/
├── .env.example                 # 统一 OpenAI 兼容协议与中间件配置占位（零明文密钥）
├── infra/                       # Docker Compose 公共底座（MySQL 8 / Redis 7 / RabbitMQ / PGVector）
├── java-micro-demos/            # Maven 父子多模块（JDK 21 + Spring Boot 3.x + Spring AI 1.0.x）
│   ├── pom.xml
│   ├── d01-approval-acl/        # D1 审批状态机 + 越权拦截 + 操作留痕（M1+M2+M3）
│   ├── d02-inventory-oversell/  # D2 库存扣减防超卖压测对比（M4）
│   ├── d03-idempotency-mq/      # D3 接口幂等 + MQ 重投防重与异步任务（M5）
│   ├── d04-redis-consistency/   # D4 Redis 双写一致性脏读窗口对比（M6）
│   ├── d05-deep-paging-export/  # D5 百万行深分页 + 异步报表导出（M7）
│   ├── d06-spring-ai-sse-mem/   # D6 Spring AI + 会话记忆 + SSE 流式与降级（M8+M9）
│   ├── d07-rag-citation-acl/    # D7 企业知识库一镜双演：引用流式 + 检索前权限拒答（M10+M11）
│   └── d09-tool-mcp-query/      # D9 Spring AI Tool Calling + MCP 连接业务查数（M12）
└── python-micro-demos/          # uv 共享虚拟环境（强制锁定 Python 3.12）
    ├── pyproject.toml
    ├── .python-version          # 3.12
    ├── d08_hybrid_eval/         # D8 混合检索三列对比（向量/BM25/RRF）+ 20 题评测小台（M10+M14）
    └── d10_langgraph_agent/     # D10 FastAPI + LangGraph 轻编排状态机 + 人工确认断点（M13）
```

## 冻结清单（D1–D10）

| 编号 | 目录名 | 对应模块 | 语言 | 体量 | 状态 |
| --- | --- | --- | --- | --- | --- |
| `D1` | `java-micro-demos/d01-approval-acl` | `M1`+`M2`+`M3` | Java | 小 | ✅ 已定稿（Gate 3A 通过） |
| `D2` | `java-micro-demos/d02-inventory-oversell` | `M4` | Java | 小 | ✅ 已定稿（Gate 2 通过） |
| `D3` | `java-micro-demos/d03-idempotency-mq` | `M5` | Java | 小 | ✅ 已定稿（Gate 3B 通过） |
| `D4` | `java-micro-demos/d04-redis-consistency` | `M6` | Java | 小 | ✅ 已定稿（Gate 3B 通过） |
| `D5` | `java-micro-demos/d05-deep-paging-export` | `M7` | Java | 小 | ✅ 已定稿（Gate 3B 通过） |
| `D6` | `java-micro-demos/d06-spring-ai-sse-mem` | `M8`+`M9` | Java | 小 | ✅ 已定稿（Batch C 交付，`18086`，待 `Gate 3C` 抽审） |
| `D7` | `java-micro-demos/d07-rag-citation-acl` | `M10`+`M11` | Java | 中 | ✅ 已定稿（Batch C 交付，`18087`，待 `Gate 3C` 抽审） |
| `D8` | `python-micro-demos/d08_hybrid_eval` | `M10`+`M14` | Python | 小 | ✅ 已定稿（Batch C 交付，`18088`，待 `Gate 3C` 抽审） |
| `D9` | `java-micro-demos/d09-tool-mcp-query` | `M12` | Java | 小 | 待开发 |
| `D10` | `python-micro-demos/d10_langgraph_agent` | `M13` | Python | 小 | 待开发 |

## 安全与验证硬标准

- 所有密钥统一走 `.env` / 环境变量，严禁明文入库。D6 读取 `demos/.env`。无有效配置时使用离线 Mock，填写 `OPENAI_API_KEY`、`OPENAI_BASE_URL`、`OPENAI_CHAT_MODEL` 后用 Spring AI 调用模型。Base URL 保留服务的版本前缀，如 `/v1`。
- 每个微 Demo 交付前必须实测编译、启动并跑通演示步骤，演示网页**标配同屏关键代码展示面板**（随按钮/模式联动切换并高亮核心语句，**逐行配大白话中文注释**，标注真实源码文件名与行号，无需切 IDE 即可授课）。
