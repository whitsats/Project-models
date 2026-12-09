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
│   └── d09-tool-mcp-query/      # D9 Tool Calling + 最小 MCP 服务：只读查数/写操作拦截/Schema 校验（M12）
└── python-micro-demos/          # uv 共享虚拟环境（强制锁定 Python 3.12）
    ├── pyproject.toml
    ├── .python-version          # 3.12
    ├── d08_hybrid_eval/         # D8 混合检索三列对比（向量/BM25/RRF）+ 20 题评测小台（M10+M14）
    └── d10_langgraph_agent/     # D10 FastAPI + LangGraph 真实 StateGraph：HITL 断点 + 步数护栏（M13）
```

## 冻结清单（D1–D10）

| 编号 | 目录名 | 对应模块 | 语言 | 端口 | 状态 |
| --- | --- | --- | --- | --- | --- |
| `D1` | `java-micro-demos/d01-approval-acl` | `M1`+`M2`+`M3` | Java | — | ✅ 已定稿（`Gate 3A` 通过） |
| `D2` | `java-micro-demos/d02-inventory-oversell` | `M4` | Java | — | ✅ 已定稿（`Gate 2` 通过） |
| `D3` | `java-micro-demos/d03-idempotency-mq` | `M5` | Java | — | ✅ 已定稿（`Gate 3B` 通过） |
| `D4` | `java-micro-demos/d04-redis-consistency` | `M6` | Java | — | ✅ 已定稿（`Gate 3B` 通过） |
| `D5` | `java-micro-demos/d05-deep-paging-export` | `M7` | Java | — | ✅ 已定稿（`Gate 3B` 通过） |
| `D6` | `java-micro-demos/d06-spring-ai-sse-mem` | `M8`+`M9` | Java | `18086` | ✅ 已定稿（`Gate 3C` 通过） |
| `D7` | `java-micro-demos/d07-rag-citation-acl` | `M10`+`M11` | Java | `18087` | ✅ 已定稿（`Gate 3C` 通过） |
| `D8` | `python-micro-demos/d08_hybrid_eval` | `M10`+`M14` | Python | `18088` | ✅ 已定稿（`Gate 3C` 通过） |
| `D9` | `java-micro-demos/d09-tool-mcp-query` | `M12` | Java | `18089` | ✅ 已定稿（`Gate 3D` 通过） |
| `D10` | `python-micro-demos/d10_langgraph_agent` | `M13` | Python | `18090` | ✅ 已定稿（`Gate 3D` 通过） |

## D9 / D10 快速启动

```bash
# D9：零 Key 离线可跑（默认绑定 127.0.0.1）
mvn -q -f demos/java-micro-demos/pom.xml -pl d09-tool-mcp-query clean package -DskipTests
java -jar demos/java-micro-demos/d09-tool-mcp-query/target/d09-tool-mcp-query.jar
# 打开 http://127.0.0.1:18089/

# D10：复用共享 uv 环境（Python 3.12）
cd demos/python-micro-demos
uv run uvicorn d10_langgraph_agent.app:app --host 127.0.0.1 --port 18090
# 打开 http://127.0.0.1:18090/
```

- `D9` 默认是**离线规则决策器**，页头显式标注；配置 `demos/.env` 的 `OPENAI_BASE_URL` / `OPENAI_API_KEY` / `OPENAI_CHAT_MODEL` 后切换为真实 function calling，工具执行仍受 MCP 白名单约束。
- `D10` 默认是**离线确定性节点**（路由/知识问答/工单均为规则实现），HITL 挂起恢复与步数护栏是真实 `langgraph` 行为。

## 同屏代码锚点生成（提交前必跑）

```bash
node demos/java-micro-demos/tools/gen-code-anchors.mjs --check    # D1–D7、D9，mismatches=0
py -3 demos/python-micro-demos/tools/gen_code_anchors.py --check  # D8/D10，mismatches=0
```

## 安全与验证硬标准

- 所有密钥统一走 `.env` / 环境变量，严禁明文入库。无有效配置时使用离线 Mock，并在页头显式标注。
- 演示服务默认绑定 `127.0.0.1`；统一响应壳 `{code, bizCode, message, data, traceId}`；坏参数/坏 JSON/缺 `Content-Type`/错方法/未知路由一律 4xx（JSON），绝不 500；提供真实 `POST /api/reset`。
- D9 在 `18089/mcp` 提供本机 Streamable HTTP，在线用 Spring AI，零 Key 时由规则选择工具。D9 页面「Java → Python Agent」可调用 `18090` 的 D10。旁路地址和超时可用 `D10_BASE_URL`、`D10_TIMEOUT_MS` 覆盖。
- 每个微 Demo 交付前必须实测编译、启动、跑通演示步骤，并确保演示网页**同屏关键代码锚点**行号与源码逐字一致（`mismatches=0`）。
