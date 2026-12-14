# 学生分发版入口与 AI 学习提示词

本页用于给学生分发 **Java + AI 全栈简历项目通用模块讲义（20 课）** 与 **10 个可一键启动单场景微 Demo（D1–D10）**。讲师可直接复制发群，学生可直接点链接阅读、下载离线包，并把提示词复制给常用 AI 助手辅助自学、跑 Demo 与模拟面试。

---

## 1. 学生分发版核心链接

### 1.1 三个主入口

| 用途 | 链接 | 说明 |
| --- | --- | --- |
| **在线讲义站（主推，免装环境）** | <https://whitsats.github.io/Project-models/> | 手机/电脑打开即读；含 20 课完整讲义、60 张 Mermaid 架构图、全站搜索与深浅色切换 |
| **离线讲义压缩包（断网可用）** | <https://github.com/whitsats/Project-models/releases/latest> | 校园网或 GitHub Pages 访问慢时直接下载压缩包，解压后双击 `index.html` 离线看全套讲义与图解 |
| **源码与 10 个微 Demo 仓库** | <https://github.com/whitsats/Project-models> | 克隆到本地后运行 `D1–D10` 单场景微 Demo（全部支持零 API Key 离线演示）与共享 Docker Compose |

### 1.2 在线讲义站高频直达页

- **20 课授课总表（首页路线图）**：<https://whitsats.github.io/Project-models/>
- **学生分发与 AI 提示词（本页在线版）**：<https://whitsats.github.io/Project-models/student-distribution/>
- **公共术语小抄（遇到黑话随时查）**：<https://whitsats.github.io/Project-models/reference/glossary/>
- **10 个微 Demo 启动说明**：<https://whitsats.github.io/Project-models/reference/demos/>
- **第 1 课 · 岗位地图与选型总纲（M0）**：<https://whitsats.github.io/Project-models/00-roadmap/M0-career-map-architecture/>
- **第 2–10 课 · Java 后端主线起点（M1）**：<https://whitsats.github.io/Project-models/01-java-backend/M1-engineering-foundation/>
- **第 11–18 课 · AI 与 Agent 主线起点（M8）**：<https://whitsats.github.io/Project-models/02-ai-agent/M8-ai-gateway-spring-ai/>
- **第 19 课 · 部署、排错与上线底线（M15）**：<https://whitsats.github.io/Project-models/03-fullstack-integration/M15-docker-deploy-troubleshooting/>
- **第 20 课 · 简历防穿帮与三层追问（M16）**：<https://whitsats.github.io/Project-models/04-interview-prep/M16-interview-defense-playbook/>

### 1.3 学习建议（基础薄弱同学必读）

1. **只学逻辑，别上来背源码**：每课盯紧 5 件事——业务痛点、请求/数据流转图、为什么不选更简单方案、出异常怎么兜底、1~2 分钟怎么口述。
2. **先看图再跑 Demo**：在线站里把架构图点「放大」看顺，再启动对应微 Demo（默认都绑定 `127.0.0.1`，端口 `18081–18090`，零 API Key 就能跑），对照网页右侧「同屏关键代码」看核心 5~15 行。
3. **分清“样板实测”和“生产推演”**：跑过的 Demo（`D1–D10`）有真实返回和数字可以写进简历；没跑过的分布式集群/分库分表/发布回滚只讲方案对比，不冒充线上经历。

---

## 2. 班级群分发通知模板（讲师可直接复制）

```text
【课程资料分发】Java + AI 全栈简历项目通用模块讲义（20 课 + 10 个微 Demo）

1. 在线讲义站（手机/电脑直接看，不用装环境，推荐收藏）：
https://whitsats.github.io/Project-models/

2. 先看这 3 个页面：
- 20 课总表：https://whitsats.github.io/Project-models/
- 公共术语小抄：https://whitsats.github.io/Project-models/reference/glossary/
- 第 1 课总纲（M0）：https://whitsats.github.io/Project-models/00-roadmap/M0-career-map-architecture/

3. 断网/离线阅读包（解压双击 index.html 直接看 20 课 + 60 张图）：
https://github.com/whitsats/Project-models/releases/latest

4. 10 个微 Demo 源码仓库（全部支持无 API Key 离线跑）：
https://github.com/whitsats/Project-models

使用提醒：
- 本套讲义按「总纲 → Java 后端 → AI/Agent/RAG/MCP → 部署排错与面试」20 课顺序推进，重点看图解逻辑和面试追问收口，不死磕底层源码。
- 自学、跑微 Demo、改简历、模拟面试可以直接复制配套 AI 提示词：
  https://whitsats.github.io/Project-models/student-distribution/
```

---

## 3. 给学生的 4 套实用 AI 提示词（直接复制使用）

### 提示词 1｜AI 自学搭子（配通用对话 AI：DeepSeek / Kimi / ChatGPT / Claude）

> **适用场景**：读完某课讲义觉得概念还是绕，想让 AI 用大白话按“5 层逻辑”带你过一遍并抽背。

```text
你是我的 Java + AI 全栈学习辅导老师，我目前编程和系统设计基础比较薄弱，目标是准备求职面试。
下面我会发给你《Java + AI 全栈简历项目讲义》里某一课的内容（或讲义链接，来源仓库：https://github.com/whitsats/Project-models ，在线站：https://whitsats.github.io/Project-models/ ）。

请你严格按以下规则带我学这一课：
1. 先用不超过 3 句大白话讲清：这个模块解决什么真实业务痛点？如果不做会出什么线上事故？
2. 用编号步骤画出/写出请求和数据流转主链路（每步一句话，不贴大段语法代码）。
3. 重点讲清“为什么不用更简单的做法”以及“出错/并发/超时时怎么兜底”。
4. 严守深度红线：只讲业务链路、工程取舍和关键参数；不要展开框架底层源码或冷门分布式理论推导；如果我问到源码层，请给我一句面试时可以体面收口的话。
5. 讲完后，给我 1 段 1~2 分钟的面试口述参考稿，然后向我提 3 道“改条件变题”（例如：去掉登录头、库存改为 0、重复回调 3 次、传错参数），等我逐题回答后再点评。

现在我要学习的课次/模块是：【填：第 X 课 M?，例如 第 6 课 M4 库存扣减与并发防超卖】
【可选：把该课讲义正文或看不懂的段落粘在这里】
```

---

### 提示词 2｜一键拉仓库跑微 Demo（配 AI 编程助手：Cursor / Antigravity / Claude Code / Codex）

> **适用场景**：想在本机把 `D1–D10` 跑起来看现象、但容易卡在环境配置和启动命令的同学。直接新建空白目录或打开工作区发给本地 AI 编程工具。

```text
请帮我把课程仓库 https://github.com/whitsats/Project-models 拉到当前电脑并跑通指定的微 Demo。

请严格按以下顺序执行，每做完一步汇报结果再走下一步：
1. 先检查本机环境：git、java（需要 JDK 21）、mvn、python / uv（Python Demo 需要 3.12）、docker 是否可用；只汇报缺失项和最小安装建议，不要擅自修改我电脑的全局系统配置。
2. 如果当前目录还没有该仓库，请执行 git clone https://github.com/whitsats/Project-models.git 并进入目录，阅读 demos/README.md 和 00-roadmap/teaching-schedule-20lessons.md 第 3 节确认启动命令与端口。
3. 本次我想启动的微 Demo 是：【填：D1~D10 中的 1 个，例如 D1 / D2 / D7 / D8 / D9 / D10】。
   - 注意：本仓库所有微 Demo 默认无需真实 API Key 即可离线演示，且仅绑定 127.0.0.1；不要向我索要真实 API Key，也不要修改业务源码。
4. 启动成功后，告诉我浏览器访问地址（http://127.0.0.1:对应端口/），并列出我要在页面上按顺序点击的 3~5 个演示动作、每个动作预期看到的现象，以及右侧“同屏关键代码”里最关键的 10 行代码到底在做什么。
5. 如果启动报错，先贴出精准报错原因和最小修复命令，不要盲目改代码。
```

---

### 提示词 3｜简历降维改写与防穿帮体检（对应第 20 课 M16）

> **适用场景**：写完简历怕被面试官一问就崩，按本课程 `M16` 防穿帮规则做降维加固。

```text
你是 Java + AI 全栈招聘面试官，请帮我按“能经得起三层追问不崩”的标准，体检并改写我的简历项目经历。

背景说明：我系统学过 https://whitsats.github.io/Project-models/ （20 课 Java + AI 通用模块讲义），但我基础较薄弱，不想在简历里吹牛或写自己接不住的技术。

请你严格遵守以下规则：
1. 逐条检查我下面贴的简历项目，挑出高危穿帮写法（例如：把单机压测写成高并发/万级 QPS、把单体写成微服务、堆砌没用过的中间件、说用了 RAG 却无评测口径、把团队项目写成独立负责、把推演方案写成已线上落地）。
2. 把每条高危写法改写成 2 个版本：
   - 【稳妥保底版】：只写我真实跑通或验证过的边界，诚实标注“单机验证/方案验证/20 题评测”等真实口径；
   - 【进阶表达版】：突出工程可控性（如状态机、条件更新、幂等键、检索前权限隔离、只读工具白名单、步数护栏），但不越界吹牛。
3. 明确帮我划清两张表：哪些内容我可以当“本机实测跑过”讲，哪些只能当“方案推演/了解”讲。
4. 基于改写后的简历，帮我生成一份 3 分钟四段式项目总述口述稿（①场景与痛点 → ②核心链路与选型 → ③一个真实坑与定位修复 → ④可复算结果与能力边界）。

下面是我的当前简历项目内容：
【粘贴你的简历项目段落】

下面是我自己实际跑通过的微 Demo 与看到的现象/数字（如实填写，没跑过就写“暂未跑”）：
【例如：跑了 D1 审批越权 403/409、D2 100 并发抢 10 件 dbWrites 100 vs 10、D7 检索前按角色拦截、D8 20 题混合召回 100%】
```

---

### 提示词 4｜10 分钟高压三层模拟面试官（对应第 20 课 M16 §5）

> **适用场景**：面试前或结课答辩前，拿 AI 当严格面试官练 10 分钟口述与追问收口。

```text
你是 Java + AI 全栈岗面试官。请对我进行一场 10 分钟的严格模拟面试。
规则：每次只问 1 个问题，必须等我回答后再追问下一题；不要替我补充答案；如果我答得含糊、只说概念没说链路、或报出的数字没有口径，直接打断并追问。

请严格按以下 5 轮推进：
1. 开场：让我用 3 分钟按“场景→方案→一个坑→结果与边界”讲清我最有把握的一个项目模块。
2. L1→L2 追问：针对我刚讲的模块追问实现细节，并故意改一个故障条件让我现场应变（例如：去掉登录头、并发把库存抢到 0、支付回调重推 3 次、模型传错参数类型、文档更新后还引用旧条款）。
3. 参数/细节追问：围绕 Java 并发/缓存/幂等 或 RAG/Agent/MCP 追问 1 个具体参数或设计边界（如 RRF 为什么有 k=60、为什么检索前做权限过滤、为什么先更库再删缓存、Agent 最大步数怎么定、HITL 为什么不能把写库放断点前）。
4. L3 权衡与 T3 源码探测：先问“为什么不用更简单的方案？失败了怎么兜底？”，再故意问 1 个底层源码或分布式理论深坑题，测试我能否诚实划边界并体面收口（不硬编）。
5. 收尾：问我“如果重做这个模块你会改哪里”，然后结束面试。

面试结束后，请给我输出结构化复盘：
- 三个维度评分（1~10 分）：逻辑清晰度、数字口径可信度、边界诚实度；
- 逐句指出我回答中“最容易在真实面试里穿帮”的 2~3 句话，并给出更稳妥的替代说法。

现在请开始第 1 题。
```
