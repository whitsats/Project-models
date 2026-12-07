# 02 - AI / Agent / RAG / MCP 主线讲义（Gate 1 冻结：M8–M14，8 讲 / 40%）

所有模块严格基于 [`templates/module-template.md`](../templates/module-template.md) 编写，以 Java+AI 目标岗真实高频点为锚，讲清工程链路、边界与参数级追问。

| 编号 | 文件名 | 讲次 | 核心逻辑重点 | 关联 Demo | 状态 |
| --- | --- | --- | --- | --- | --- |
| `M8` | `M8-ai-gateway-spring-ai.md` | 1 讲 | OpenAI 兼容协议与 Spring AI `ChatClient` 抽象、模型网关、Prompt 模板、结构化输出与超时降级 | `D6` | ✅ 已定稿（Batch C 交付，待 `Gate 3C` 抽审） |
| `M9` | `M9-memory-context-sse.md` | 1 讲 | 会话记忆持久化（Redis/MySQL）、滑动窗口/摘要压缩与 Token 控费；SSE 分块流式推送与断连中止 | `D6` | ✅ 已定稿（Batch C 交付，待 `Gate 3C` 抽审） |
| `M10` | `M10-rag-ingestion-hybrid.md` | 2 讲 | 文档解析短板（PDF/表格）、Chunking 策略、Embedding/向量库选型、向量+BM25 混合召回与 RRF(`1/(60+rank)`) | `D7` `D8` | ✅ 已定稿（Batch C 交付，待 `Gate 3C` 抽审） |
| `M11` | `M11-rag-rerank-citation-acl.md` | 1 讲 | Reranker 独立精排、原文引用溯源防幻觉、**检索前权限过滤**（防越权泄露）与增量更新 | `D7` | ✅ 已定稿（Batch C 交付，待 `Gate 3C` 抽审） |
| `M12` | `M12-tool-calling-mcp.md` | 1 讲 | 工具注册→Schema→模型选工具→入参校验→执行回填；MCP 协议与 Stdio/Streamable HTTP 边界及连接演示 | `D9` | 待编写 |
| `M13` | `M13-agent-orchestration-python.md` | 1 讲 | ReAct/意图路由/状态机编排、最大步数与人工介入(HITL)；Java + FastAPI/LangGraph 轻旁路与 Dify 边界 | `D10` | 待编写 |
| `M14` | `M14-ai-eval-cost-observability.md` | 1 讲 | 检索/答案/权限三层评测（Recall@K / 引用率 / 拒答率）、Token 预算限流与全链路 Trace 日志 | `D8` | 待编写 |
| `M18` | `M18-restricted-chatbi.md` | 选修 | 为什么通用 Text2SQL 不可靠（<40%）；固定宽表 + 口径字典 + SQL 校验边界（不占主课时） | — | 选修待定 |
