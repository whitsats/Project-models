# M1 工程底座：Spring Boot 3 + JDK 21 分层、DTO/VO/Entity 边界、全局异常与 TraceId 日志

> **所属技术域**：Java 底座 · 工程骨架与可维护性（后面 19 讲全部跑在这层地基上）
> **掌握目标**：看懂两张图（分层架构 + 一次请求的流转），能用 1~2 分钟口述「为什么要分层、三种对象各管什么、异常和日志怎么收口」
> **开讲顺序（给基础薄弱的同学）**：先花 3 分钟看 **§0 术语小抄**（Controller/Service/Entity 到底是干啥的），再看 §1–§2 的场景与图解，最后看 §4 代码锚点——**别一上来就读代码**。
> **配套微 Demo**：`demos/java-micro-demos/d01-approval-acl`（审批单接口，一套代码同时演示分层、异常、TraceId）
> **深度边界**：T1/T2 讲透（为什么分层、数据怎么流、出错怎么兜）；**不讲** Spring IoC 容器源码、AOP 代理生成细节、DispatcherServlet 源码，被追问时按 §7.3 收口。

---

## 0. 开讲前 3 分钟：技术栈与术语小抄（可随时回看）

> 这一节不要求背，只要求「看到词不慌」。看不懂代码没关系，先看懂**每个东西是干什么用的**。

### 0.1 用一句话说清这个模块在干什么

一个后端项目有几百个接口，如果每个人按自己的习惯写，三个月后就没人敢改。
本模块要解决的就是：**给「一个请求从进门到出门」定死规矩**——谁负责接活、谁负责判断、错误怎么回、日志怎么查。

> 类比：一家餐厅。**服务员**（Controller）只负责点单和上菜，**厨师**（Service）负责做菜，**仓库**（数据库）只管存货。
> 服务员冲进厨房自己炒菜，出餐当天可能更快，但一旦换菜单（改需求）就全乱——这就是不分层的代价。

### 0.2 技术栈白话版：每个东西是啥、在这儿干啥、为什么是它

| 技术 | 一句话它是什么（类比） | 在本模块干什么 | 为什么必须是它 |
| --- | --- | --- | --- |
| **Spring Boot 3** | Java 的「开箱即用脚手架」，一个 `main` 方法就能起服务 | 把 Web 接口、数据库连接、JSON 转换、日志一次装配好 | 传统 Spring 要手写一堆 XML；学生第一次课不该花两小时调配置 |
| **JDK 21 LTS** | Java 的语言版本（长期支持版） | 用 `record` 写 DTO/VO/Entity，用 `switch` 表达式分角色 | `record` 一行就替代几十行 getter/setter，讲义里能把重点留给逻辑 |
| **Spring MVC** | 「把 HTTP 请求分派给方法」的那一层 | `@RestController` / `@GetMapping` / `@PostMapping` 的落点 | 简历项目 95% 是「HTTP 进、JSON 出」，不用它就得手写 Servlet |
| **DTO / VO / Entity** | 同一张单据的「三种身份」：进门登记表 / 出门展示牌 / 仓库档案 | 划清「什么字段能进、什么字段能出、什么字段能存」 | 一个类通吃时，数据库字段会直接暴露给前端（含内部字段），且改表就崩接口 |
| **`@RestControllerAdvice`** | 全项目统一的「错误出口」 | 所有异常在这里翻译成统一格式 + 正确状态码 | 否则每个方法各写 try/catch，前端收到 200 也可能是失败的 |
| **SLF4J + MDC** | 打日志的门面 + 「线程私有的小抽屉」 | 每个请求一个 `traceId`，自动带进每一行日志 | 日志里没有请求号，线上排查只能靠猜时间 |
| **统一响应壳 `ApiResult`** | 所有接口返回值外面套的同一个信封 | 前端只认一套结构：`code / bizCode / message / data / traceId` | 有的接口返数组、有的返对象、出错返字符串，前端要写 N 个分支 |
| **H2（内嵌数据库）** | 跟着程序一起跑的小数据库，程序一停就没了 | Demo 用它，省掉「先装 MySQL 才能跑」这一步 | 课堂要一键启动；已预置 MySQL 驱动，改 4 行配置即可切真库 |

> **为什么本模块「分层」和「统一出口」要一起讲？**
> 分层解决**写的时候不乱**，统一出口解决**坏的时候好查**。只分层不统一异常，出错时前端仍拿不到可读信息；只统一异常不分层，错误信息里全是 SQL 和内部字段。

### 0.3 术语表：十二个必须张口就来的词

| 术语 | 大白话（类比） | 在本讲义哪里出现 |
| --- | --- | --- |
| **分层（Layered）** | 前厅 / 后厨 / 仓库各管一段，不越界 | §1 痛点、§2.1 架构图 |
| **Controller** | 前厅服务员：接单、上菜，不炒菜 | §2.1、§4 代码① |
| **Service** | 厨师：所有「该怎么办」的判断都在这里 | §2.2 时序图、§4 |
| **Repository / DAO** | 仓库管理员：只负责存取，不做业务判断 | §2.1 |
| **Entity** | 仓库档案：和数据库表一一对应，字段最全 | §1 痛点、§3 选型表 |
| **DTO** | 进门登记表：只收前端该传的字段 | §3、§4 代码① |
| **VO** | 出门展示牌：只放这个角色该看的字段 | §3、`TicketVO` |
| **全局异常处理器** | 统一的「投诉受理窗口」 | §2.2、§4 代码③ |
| **统一响应壳** | 所有回信套同一个信封，收件人不用猜格式 | §4 代码② |
| **HTTP 状态码** | 回信的「邮戳」：401 没登录 / 403 没权限 / 409 状态冲突 | §2.2、§6 |
| **TraceId** | 一次请求的「快递单号」 | §2.1、§4 代码④ |
| **MDC** | 每个线程自己的小抽屉，日志格式能直接取里面的号 | §4 代码④、§5 兜底 2 |

> 本模块只用到这 12 个词。**状态机、行级数据权限** 属于 `M2` / `M3`，这里只点名不展开。

---

## 1. 业务场景与痛点逻辑

- **一句话定位**：把「接口怎么写」从个人习惯变成团队规矩，让**加需求不用翻旧代码、出故障能一句话定位**。

- **不做的后果（核心痛点）**：下面四种写法在课程设计里都「能跑」，但一进公司就会被 review 打回：

  | 现象 | 业务后果 | 技术根因（一句话） |
  | --- | --- | --- |
  | Controller 里直接写 SQL + 业务判断 | 改一个字段要动 5 个接口；同一段校验复制 3 份，改漏一处就是线上 bug | 没有分层，业务逻辑和 HTTP 协议、数据库绑死 |
  | Entity 直接返回给前端 | 内部字段（`owner_id`、`version`、手机号）全暴露；改表结构 = 改接口契约 | 存储模型和展示模型混成一个类 |
  | 每个方法各写 `try/catch`，失败也 `return 200` | 前端要判 5 种返回格式；监控看不到错误率（全是 200） | 没有统一异常出口，错误被就地吞掉 |
  | 日志里没有请求号 | 用户说「我点了没反应」，你只能按时间翻几万行 | 一次请求的多条日志之间没有共同标识 |

  > 教学重点：**分层不是为了「好看」，是为了「改得动」**。面试官问「你项目为什么分层」时，标准答案不是「规范要求」，而是「我改一个需求要碰几层」。

### 跨行业简历场景换皮对照（同一套技术逻辑，适配不同简历项目）

| 行业/项目类型 | 该模块对应的具体业务功能 | 面试可套用的痛点描述 |
| --- | --- | --- |
| OA / 审批（`B1`） | 审批单提交、审批、驳回接口 | 「同一张单据有 4 个接口，早期每个接口各写一遍校验，改规则时漏改一个」 |
| CRM / SaaS（`A4`） | 客户、商机、合同的增删改查 | 「Entity 直返前端，把内部负责人 ID 和审计字段全带出去了」 |
| 电商 / 交易（`A1`） | 订单查询、下单、售后 | 「订单接口出错只返回 500，客服拿不到任何可定位信息」 |
| 客服 / 工单（`C1`） | 工单创建、流转、关闭 | 「用户报错截图只有一句『系统繁忙』，排查全靠猜」 |
| 费控 / 报销（`B3`） | 报销单提交与审核 | 「金额字段在 DTO、Entity、VO 里名字各不相同，联调时对不上」 |

> 这五类场景的**技术骨架完全一样**：接收请求 → 校验 → 处理 → 落库 → 返回。简历换的是业务名词，讲的是同一套分层与收口逻辑。

---

## 2. 架构与技术逻辑图解（核心必看）

### 2.1 组件架构图（谁和谁连、各自管什么）

```mermaid
flowchart LR
    U["浏览器 / 前端"] --> F["TraceIdFilter<br/>发链路号进 MDC"]
    F --> C["Controller<br/>只接参数 + 认证"]
    C -->|"DTO 进门"| S["Service<br/>业务判断 / 事务边界"]
    S --> R["Repository<br/>只存取，不判断"]
    R --> DB[("MySQL / H2<br/>ticket 表")]
    S -->|"Entity 转 VO"| V["VO 出门<br/>只含该角色该看的字段"]
    V --> C
    C --> E["ApiResult 统一响应壳"]
    E --> U
    S -.抛业务异常.-> H["GlobalExceptionHandler<br/>统一翻译 401/403/409/500"]
    H --> E
```

- **Filter（过滤层）**：请求进门第一站，发 `traceId`、写响应头，**不改业务**。
- **Controller**：只做「取参数 → 认证出人 → 交给 Service」，一行业务判断都没有。
- **Service**：业务判断、状态机、权限、事务边界，全在这层；出错就丢 `BizException`。
- **Repository**：只拼 SQL 存取，不做「能不能审批」这种判断。
- **Entity / DTO / VO**：三种对象在三处边界上换手，见下表。

**读图小抄（图里每个元素的边界含义）**：

| 图里的元素 | 它代表什么 | 为什么画在这里 |
| --- | --- | --- |
| `DTO 进门` | 前端 → Controller 的入参对象 | 这里是**字段准入**的唯一关口：多传的字段直接丢弃 |
| `Entity 转 VO` | Service 内部把库里的行转成展示对象 | 这里是**字段出口**的关口：`owner_id`、`version` 出不去 |
| 虚线「抛业务异常」 | `throw new BizException(403, ...)` | 异常也是一种「跨层通信」，不该被下层吞掉 |
| `ApiResult 统一响应壳` | 成功/失败都套同一个信封 | 前端只写一套解析逻辑，监控也能按 `code` 统计 |

### 2.2 核心请求流转时序图（一次审批，含失败分支）

```mermaid
sequenceDiagram
    autonumber
    participant U as 浏览器
    participant F as TraceIdFilter
    participant C as Controller
    participant S as Service
    participant D as 数据库
    participant H as 全局异常处理器

    U->>F: POST /api/tickets/1/approve（带 X-User-Id）
    F->>F: 生成 tr-xxxx，写进 MDC + 响应头
    F->>C: 放行
    C->>S: authenticate 出 UserAccount，再调 approve
    S->>D: 查单据（SELECT，Entity）
    S->>S: 三层权限 + 状态机判断
    alt 校验通过
        S->>D: UPDATE ... WHERE id = ? AND status = 旧状态
        S->>D: INSERT audit_log（SUCCESS，随主事务同提交）
        S-->>C: 返回 TicketVO
        C-->>U: 200 + ApiResult{code:0, bizCode:OK}
    else 越权 / 非法流转
        S->>D: INSERT audit_log（DENIED，REQUIRES_NEW 独立事务）
        S-->>H: throw BizException(403/409, bizCode)
        H-->>U: 403/409 + ApiResult{code, bizCode, message, traceId}
    end
    Note over F,U: 无论成功失败，日志每一行都带同一个 traceId
```

---

## 3. 技术选型逻辑（为什么选它，不选别的）

| 组件/技术 | 在本链路里的职责 | 为什么选它（对比更简单或同类替代方案） |
| --- | --- | --- |
| **三层分层（Controller / Service / Repository）** | 把「协议」「业务」「存取」拆开 | 对比「全塞 Controller」：小项目确实更快，但改需求时要同时改协议和 SQL；分层让业务能被单元测试直接调用 |
| **Entity + DTO + VO 三件套** | 存储模型 / 入参模型 / 出参模型分离 | 对比「一个类通吃」：省事，但会把内部字段带给前端，且**改表就改接口**；对比「直接返 Map」：连字段名都没人校验，前端全靠猜 |
| **`@RestControllerAdvice`** | 统一异常出口 | 对比「每个方法 try/catch」：重复写、容易吞异常；对比「直接抛 500」：前端拿不到可读原因 |
| **`BizException(status, code, message)`** | 让异常自带 HTTP 状态码与业务码 | 对比「只用 RuntimeException」：所有错误都变成 500，监控里分不清「用户没权限」和「数据库挂了」 |
| **`ApiResult` 统一壳** | 成功/失败同一种结构 | 对比「裸返回对象」：出错时结构变了，前端要写两套解析；注意**壳里的 code 和 HTTP 状态码要同时正确**，只改一个就是假成功 |
| **TraceId：Filter + MDC** | 每个请求一个号，日志自动带 | 对比「日志里手拼订单号」：不是所有请求都有订单号（列表查询就没有）；对比「上 SkyWalking」：那是分布式链路追踪，本地项目属于过度设计，面试可一句话收口 |
| **`record`（JDK 21）** | 写 DTO/VO/Entity | 对比 Lombok `@Data`：要装插件、`equals` 语义容易出错；`record` 是不可变值对象，天然适合跨层传递 |
| **H2 + 预置 MySQL 驱动** | Demo 零依赖启动，随时可切真库 | 对比「必须装 MySQL」：课堂环境最容易卡在装库；对比「用 Mock 数据」：演示不出事务和真实 SQL |

> **选型结论（一句话背下来）**：**分层让代码改得动，三件套让字段不越界，统一出口让故障可定位，TraceId 让日志能串起来**——四件事各管一段，缺一个都会在面试追问里露馅。

---

## 4. 工程落地逻辑与关键代码点睛

按请求真实执行顺序拆成 4 步（每步写清：做什么 / 判断条件 / 输入输出）：

1. **第一步 · 进门发号**：Filter 生成 `traceId` 放进 MDC，写进响应头；`finally` 里清掉（线程池会复用线程，不清就串号）。
2. **第二步 · Controller 接单**：只从请求里取参数（DTO / Header），`authenticate` 出 `UserAccount`，**不做业务判断**，直接调 Service。
3. **第三步 · Service 判断**：权限、状态机、条件更新依次收口；查出的是 `Entity`，返回前转成 `VO`。
4. **第四步 · 统一出门**：成功返回 `ApiResult.ok(...)`；任何 `BizException` 交给 `@RestControllerAdvice` 翻译成对应状态码 + 同一套壳。

### 关键代码/配置片段（仅作落地锚点，不讲语法细节）

```java
// ① 文件：demos/java-micro-demos/d01-approval-acl/src/main/java/com/example/approval/web/ApprovalController.java · L57–L62
// Controller 的全部职责：取参数 → 认证出「人」→ 交给 service，业务判断一行都没有
@GetMapping("/tickets")
public ApiResult<List<TicketVO>> tickets(@RequestHeader(value = "X-User-Id", required = false) String userId) {
    UserAccount user = permission.authenticate(userId);   // 认不出人 → 401，后面全走不到
    return ApiResult.ok(approval.list(user));             // 返回 VO，不返回 Entity
}

// ② 文件：.../web/vo/TicketVO.java · L7  与  .../web/dto/ApproveRequest.java · L4
// 三种对象的边界：DTO 只收该传的，VO 只放该看的，Entity 只在 service 内部流转
public record TicketVO(long id, String code, String title, String ownerName, String deptName,
                       int amount, String status, String statusText, boolean canApprove) {}

// ③ 文件：.../web/GlobalExceptionHandler.java · L25–L45（另有 L47–L52 映射 404、L54–L59 映射 405、L61–L68 映射参数错误 400、L70–L76 映射媒体类型错误 415）
// 统一出口：业务异常按自己的状态码走（warn），未知异常一律 500 + 全栈（error）
@ExceptionHandler(BizException.class)
public ResponseEntity<ApiResult<Void>> onBiz(BizException e) {
    log.warn("[{}] 业务拦截 {} - {}", TraceIdHolder.current(), e.code(), e.getMessage());
    return ResponseEntity.status(e.status()).body(ApiResult.fail(e.status(), e.code(), e.getMessage()));
}

@ExceptionHandler(Exception.class)
public ResponseEntity<ApiResult<Void>> onUnknown(Exception e) {
    log.error("[{}] 未预期异常", TraceIdHolder.current(), e);     // traceId 让日志和前端报错能对上
    return ResponseEntity.internalServerError()
            .body(ApiResult.fail(500, "INTERNAL_ERROR", "服务器开小差了，请把 traceId 提供给客服"));
}

// ④ 文件：.../web/TraceIdFilter.java · L30–L38
// 一个请求一个号：进 MDC（日志自动带）→ 回写响应头（用户能念出来）→ finally 清掉（防串号）
String traceId = "tr-" + UUID.randomUUID().toString().substring(0, 8);
MDC.put(TraceIdHolder.KEY, traceId);
if (response instanceof HttpServletResponse http) {
    http.setHeader("X-Trace-Id", traceId);
}
try {
    chain.doFilter(request, response);
} finally {
    MDC.remove(TraceIdHolder.KEY);
}
```

### 接口契约与回归：把 D1 的审批接口写成可重跑用例

分层管的是「代码怎么摆」，**契约管的是「接口答应给调用方什么」**。契约有四件事，缺一件联调就会扯皮：

| 契约项 | 具体约定 | 这份讲义里谁负责 |
| --- | --- | --- |
| 路径与方法 | `POST /api/tickets/{id}/approve`，必须是 JSON 请求体 | Controller 的注解 |
| 入参 | 必填 `decision`（`APPROVED` / `REJECTED`），可选 `reason` | DTO + 参数校验 |
| 出参 | HTTP 状态码 + `code` / `bizCode` / `message` / `data` / `traceId` | `ApiResult` + 全局异常处理器 |
| 副作用 | 单据状态只能按状态机变一次；每次尝试都留一条审计 | Service + `AuditService` |

**「回归」不是跑一遍看没报错，而是把「同一份输入应该得到同一份结果」写成用例，每次改动后重跑。** 下面 8 条用例（第 0 条是开局重置）覆盖了 D1 审批接口最常见的四类结果（成功、无权限、状态冲突、请求格式错）：

| # | 输入 | 期望 HTTP | 期望 `bizCode` | 期望单据状态 | 期望审计 `result` |
| --- | --- | --- | --- | --- | --- |
| 0 | 开局先 `POST /api/reset` | `200` | `OK` | 4 张单回到 `PENDING / PENDING / PENDING / APPROVED` | 只剩 1 条 `RESET` · `SUCCESS` |
| 1 | 无 `X-User-Id` 查列表 | `401` | `UNAUTHENTICATED` | 不变 | 不写（认不出人，不记业务动作） |
| 2 | 员工 `1001` 审批 #1 | `403` | `ROLE_DENIED` | 仍为 `PENDING` | `DENIED` |
| 3 | 主管 `1002` 审批跨部门 #3 | `403` | `SCOPE_DENIED` | 仍为 `PENDING` | `DENIED` |
| 4 | 主管 `1002` 审批 #1 | `200` | `OK` | `PENDING → APPROVED` | `SUCCESS` |
| 5 | 再审批一次 #1 | `409` | `STATE_ILLEGAL` | 仍为 `APPROVED`（不重复生效） | `DENIED` |
| 6 | 请求体坏掉（发 `{`） | `400` | `BAD_JSON` | 不变 | 不写（没进到业务层） |
| 7 | 缺 `Content-Type` | `415` | `UNSUPPORTED_MEDIA_TYPE` | 不变 | 不写（没进到业务层） |

> 第 5 条是最容易被漏掉的一条：**「成功一次」不等于「只有一次」**。回归用例必须包含「再点一次」，否则幂等和状态机的缺陷永远测不出来（幂等在 `M5` 展开，状态机在 `M3` 展开）。

> 第 0 条同样不能省：**回归的第一步不是打接口，是把数据重置到已知状态。** 上一轮已经把 #1 改成 `APPROVED`，不重置就直接跑第二轮，第 4 条会拿到 `409 STATE_ILLEGAL`——看上去像“接口坏了”，实际是用例前提被上一轮改掉了。

仓库里带了一个可直接跑两轮的脚本：`demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py`。它每轮开头先 `POST /api/reset`，再逐例核对 **HTTP + `bizCode` + 单据状态 + 审计**，全部通过才退出 0：

```bash
# 终端 A：起 D1（已打包时）
java -jar demos/java-micro-demos/d01-approval-acl/target/d01-approval-acl.jar
# 终端 B：连跑两轮（脚本自己重置）
python demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py; echo "round1=$?"
python demos/java-micro-demos/d01-approval-acl/scripts/regress_d1.py; echo "round2=$?"
```

**本机实测（2026-12-09，两轮）**：两轮都是 `SUMMARY passed=27/27`、退出码 `0`，逐行输出相同。27 条断言覆盖了上面 8 条用例的 HTTP 状态码与 `bizCode`、`#1/#2/#3` 的最终状态，以及审计序列 `[(1,APPROVE,DENIED), (1,APPROVE,SUCCESS), (3,APPROVE,DENIED), (1,APPROVE,DENIED), (0,RESET,SUCCESS)]`。

**行级可见性也是契约，不是脚本的妥协**：脚本断言主管 `1002` 的列表是 `[1, 2, 4]`，财务 `1003` 是 `[1, 2, 3, 4]`。`#3` 属于市场部，主管本来就看不到——所以判“#3 仍是 `PENDING`”必须用能看见它的身份（`1003`）查。用主管查完拿到空，不能当成“数据丢了”，也不能把断言改宽来迁就。

一条命令手查同一件事（值已按 D1 核对）：

```bash
U='http://127.0.0.1:18081'
# 全量状态（财务 1003 能看到 4 张）：应只有 #1 变成 APPROVED
curl -s "$U/api/tickets" -H 'X-User-Id: 1003' | python -c 'import json,sys;print([(t["id"],t["status"]) for t in json.load(sys.stdin)["data"]])'
# 行级可见性（主管 1002 只看得到 1/2/4）：#3 不在列表里，不是被删了
curl -s "$U/api/tickets" -H 'X-User-Id: 1002' | python -c 'import json,sys;print([t["id"] for t in json.load(sys.stdin)["data"]])'
```

**两轮一致才算通过**：第一轮跑完，**再 `POST /api/reset`**，然后原样跑第二轮。两轮的 27 条断言应逐行相同。不一致通常只有两种原因：数据没重置干净，或者用例依赖了上一轮的副作用。

> 现场核对时记住：`RESET` 本身也会写一条 `SUCCESS` 审计（操作人“系统”），所以重置后审计里应有 1 条记录，不是 0 条。

**字段变更怎么不破坏前端（兼容性判断）**：

- **加字段是兼容的**：VO 里新增一个 `canApprove`，老前端不认识就忽略，不会崩。本 Demo 的「按角色算 `canApprove`」就是这么加的。
- **改字段名、改类型、删字段是破坏性的**：把 `amount` 从 `int` 改成 `string`，前端一算金额就 `NaN`。真要做就开新版本路径（`/v2/...`）或新旧字段并存一个版本周期，等调用方全部切完再删。
- **不要靠「前端会兼容」赌**：DTO 对未声明字段的态度要写进约定（本 Demo 用 JSON Schema 的 `additionalProperties: false` 在工具侧拒绝脏参数，见 `M12`）；契约测试跑在 CI 里，比口头约定可靠。

> **面试可用的一句话解释**：异常不吞、字段不越界、日志有单号、契约有回归——前三条决定「出事时能不能定位」，第四条决定「改完会不会把老功能改坏」。

---

## 5. 异常边界与线上兜底逻辑

> 先说明两个词：**幂等**=同一请求重复到达只生效一次（`M5` 展开）；**事务边界**=哪些写操作必须一起成功或一起失败。

1. **异常被吞掉（最致命）**
   - **根因逻辑**：`try { ... } catch (Exception e) { return null; }` 看起来「不会崩」，实际上把故障变成了「静默失败」：前端拿 200 却啥也没做，日志里只有一行无上下文的栈。
   - **标准兜底方案**：**只在一个地方 catch**（全局异常处理器）。业务层该抛就抛，用 `BizException` 带上状态码和业务码；未知异常统一 500 并打全栈，响应里回一个 `traceId`。

2. **TraceId 只打日志、不返回给前端**
   - **根因逻辑**：用户只能描述「我点了没反应」，客服无法把这句话映射到具体日志行。
   - **标准兜底方案**：**双通道**——响应头 `X-Trace-Id` + 响应体 `traceId`；日志格式里用 `%X{traceId}` 自动带。别在 `finally` 忘了 `MDC.remove`，Tomcat 线程复用会让 A 用户的号出现在 B 用户的日志里。
   - **反面做法（必被追问）**：把请求参数整段拼进日志当「链路号」——里面有手机号、金额，属于日志泄露个人信息。

3. **Entity 直接返回 / 事务边界放错**
   - **根因逻辑**：Entity 直返会把 `owner_id`、`version`、内部备注带给前端（越权信息泄露），而且数据库一改字段接口就崩；`@Transactional` 加在 Controller 上则会让事务覆盖「参数解析」等不该管的范围。
   - **标准兜底方案**：出口统一走 VO（本 Demo 的 `TicketVO` 就是这么做的）；事务注解只加在 Service 的**写方法**上。

4. **审计留痕的事务边界放错（成功与拒绝必须区分）**
   - **根因逻辑**：`approve()` 标注了 `@Transactional`——若**拒绝留痕（DENIED）**与业务同事务，抛 403 回滚时会把越权证据一起冲掉；反过来，若**成功留痕（SUCCESS）**也走独立事务，一旦主事务提交失败回滚，就会留下「业务未改但审计写成功」的假成功幽灵记录。
   - **标准兜底方案**：**拒绝留痕走独立事务**（`Propagation.REQUIRES_NEW`，见 `AuditService` L28）；**成功留痕随业务主事务同提交**（`AuditService` L34），保证业务与成功证据同成同败，`M2` 会再展开。

---

## 6. 配套微 Demo 演示指引

- **演示目录**：`demos/java-micro-demos/d01-approval-acl`
- **演示目的**：验证 3 个现象——① Entity→VO 边界（屏蔽内部字段 `owner_id`/`dept_id`/`version`，按当前角色计算 `canApprove`）；② 错误统一走一种壳，同时带齐 HTTP 状态码、业务码 `bizCode` 与 `traceId`；③ 同一次请求的日志（`收到审批请求` → `审批完成`）与审计记录共用同一个链路号。
- **课堂演示步骤**：
  1. 启动：`mvn -f demos/java-micro-demos/pom.xml -pl d01-approval-acl spring-boot:run`
  2. 打开 <http://127.0.0.1:18081/>，切到「李主管」点一次「通过」，看右下角提示里的 `traceId`。
  3. 回终端搜索该号：能看到「收到审批请求」与「审批完成」两行，号是同一个；再去页面右栏审计列表，同一号也在。
  4. 把页面身份切到「张小明（普通员工）」，再点一次「通过」：拿到 403 的统一壳（含 `code=403`、`bizCode=ROLE_DENIED`、`message`、`traceId`）。

- **命令行版（便于现场不带浏览器）**：

  ```bash
  # 正常审批
  curl -X POST "http://127.0.0.1:18081/api/tickets/1/approve" \
       -H "X-User-Id: 1002" -H "Content-Type: application/json" \
       -d '{"decision":"APPROVED","reason":"ok"}'
  # 未登录：看统一壳 + 401
  curl "http://127.0.0.1:18081/api/tickets"
  # 看响应头里的链路号
  curl -D - -o /dev/null -H "X-User-Id: 1002" "http://127.0.0.1:18081/api/tickets"
  ```

- **本机实测结果（2026-12-07，`java -jar` 启动后 curl 实测）**：

  | 场景 | 请求 | 实测返回 |
  | --- | --- | --- |
  | 未登录访问列表 | `GET /api/tickets`（无头） | `401` + `bizCode=UNAUTHENTICATED` + `未登录：请求头缺少 X-User-Id` + `traceId` |
  | 非法格式登录头 | `GET /api/tickets`（`X-User-Id: abc`） | `401` + `bizCode=UNAUTHENTICATED` + `登录态无效：X-User-Id 格式非法`（**不是 500**） |
  | 正常审批 | 主管审 #1 | `200` + `bizCode=OK` + `statusText=已通过`，日志含同号「收到审批请求 / 审批完成」 |
  | 越权（功能权限） | 员工审 #1 | `403` + `bizCode=ROLE_DENIED` + `越权拦截：普通员工没有审批权限` |
  | 越权（数据范围） | 主管审跨部门 #3 | `403` + `bizCode=SCOPE_DENIED` + `越权拦截：该单据不在你的数据范围内` |
  | 重复审批（已通过再点一次） | 主管再批 #1 | `409` + `bizCode=STATE_ILLEGAL` + `非法流转：单据当前为【已通过】` |
  | 空请求体审批 | `POST /api/tickets/1/approve`（无 body） | `400` + `bizCode=BAD_DECISION` + 要求显式传入 `decision`（不隐式同意） |
  | 参数类型错 | `GET /api/audit?limit=abc` | `400` + `bizCode=BAD_PARAM` + `请求参数格式不正确：limit`（**不是 500**） |
  | 请求体坏掉 | `-d '{bad json'` | `400` + `bizCode=BAD_JSON` + `请求体格式不正确（JSON 解析失败）`（**不是 500**） |
  | 链路号 | 任意请求响应头 | `X-Trace-Id: tr-xxxxxxxx`，与响应体 `traceId` 一致 |

  > 上课请引导学生看两点：**同一个故障在响应里长什么样**（统一壳），以及**这个号在日志和审计里都能搜到**。

---

## 7. 面试实战包（防穿帮）

### 7.1 简历稳妥写法（不吹过头）

- **基础稳妥版**：
  「负责后端接口规范与工程骨架：按 Controller / Service / Repository 分层，入参用 DTO、出参用 VO、数据库实体不外泄；统一异常出口返回一致的状态码与业务码，并接入基于 MDC 的 traceId，让日志可按请求串起来。」
- **进阶表达版**：
  「项目初期接口各自 try-catch、实体直返，联调与排障成本很高。我推动了统一约定：全局异常处理器 + 统一响应壳（code/bizCode/message/data/traceId）、Entity→VO 转换隔离内部字段、Filter 注入 traceId 并回写响应头；顺带理清了审计事务边界——拒绝留痕走独立事务（REQUIRES_NEW）防回滚丢证据，成功留痕随业务同事务提交防假成功。」
  > 注意：不要说「设计了微服务网关」「做了全链路追踪平台」，那是另一回事。

### 7.2 1~2 分钟面试口述提纲

> 按「业务痛点 → 技术选型 → 流转逻辑 → 异常兜底」四段式，约 250 字：

「我负责的是后端的工程骨架。最早的写法是 Controller 里直接写 SQL 和业务判断，实体类直接返回给前端，异常各写各的 try-catch——结果就是改一个字段要动好几个接口，出错时前端只看到 500，客服也说不清问题。
后来我按三层做了拆分：Controller 只接参数和认证，Service 放业务判断和事务，Repository 只管 SQL；入参用 DTO，出参用 VO，数据库实体不出 Service 层，这样内部字段不会泄露，改表也不影响接口契约。
异常统一交给 `@RestControllerAdvice`，业务异常带 HTTP 状态码和业务码，返回同一个壳 `code/bizCode/message/data/traceId`。日志这边用 Filter 给每个请求发一个 traceId 放进 MDC，同时回写响应头，所以用户报错截图里的号能直接在日志和审计表里搜到。
踩过的一个坑是审计事务边界：越权拒绝时的审计如果和业务同事务，抛 403 回滚后证据会一起消失，所以拒绝留痕改成 REQUIRES_NEW 独立事务；而成功留痕仍与业务同事务提交，避免业务回滚却留下假成功记录。」

### 7.3 高频追问与体面收口（3~5 题）

- **Q1（L1）：为什么一定要分三层？小项目一个类写完不是更快？**
  - **回答要点**：分层的收益在「改」不在「写」：业务判断被抽到 Service 后，可以被单元测试直接调用，也能被定时任务、MQ 消费者复用；Controller 里只剩协议转换，换 HTTP 框架不用改业务。
  - **防穿帮边界**：被追问「是不是过度设计」时收口：「我们按团队规模做了裁剪，只分三层，没有做 DDD 的四层和领域事件。」

- **Q2（L2）：DTO / VO / Entity 三件套太啰嗦，用一个类不行吗？**
  - **回答要点**：三者生命周期不同：Entity 跟表走，DTO 跟接口契约走，VO 跟页面走。合成一个的直接后果是**内部字段外泄**（比如 `owner_id`、`is_deleted`）和**改表即改接口**。字段少的小项目可以合并，但要能说清代价。
  - **防穿帮边界**：不要说「我们用了 MapStruct 自动转换」除非真用过；本 Demo 是手写转换，答「转换用构造函数/静态工厂，量大再引 MapStruct」即可。

- **Q3（L2）：统一响应壳里的 code 和 HTTP 状态码，为什么要两个？**
  - **回答要点**：HTTP 状态码给**基础设施**看（网关、监控、重试策略），业务 code 给**业务前端**看（同一 403 下有 `ROLE_DENIED` 和 `SCOPE_DENIED` 两种处理方式）。两者要对齐，壳里写 `code:0` 但 HTTP 返回 500 就是「假成功」。
  - **防穿帮边界**：如果面试官坚持「RESTful 应该只用状态码」，答「我们也保留纯状态码语义，业务码是附加信息，不影响状态码本身的正确性」。

- **Q4（L3）：traceId 为什么用 MDC，不用参数一路传？**
  - **回答要点**：MDC 是线程上下文，日志格式里 `%X{traceId}` 自动带，业务方法签名不用被污染；一路传参要改几十个方法签名，还容易漏。代价是**必须记得 `finally` 清理**，否则线程池复用会串号；跨线程（异步、线程池）需要手动传递。
  - **防穿帮边界**：被问「异步任务/线程池里怎么传」时答：「我们用 TaskDecorator 把 MDC 复制到子线程，更完整的跨服务链路是 SkyWalking 这类 APM 的事，我们只做到单服务内。」

- **Q5（L3，深水区收口）：`@RestControllerAdvice` 内部是怎么被 Spring 织进去的？**
  - **回答要点**：它是基于 `HandlerExceptionResolver` 的机制，在请求处理链上捕获异常后按异常类型匹配 `@ExceptionHandler`。
  - **防穿帮边界**：「具体到 `ExceptionHandlerExceptionResolver` 的匹配顺序和缓存细节，我读过文档但没有逐行看源码。」——**承认边界比硬编答案安全得多。**

> **T3 收口话术（通用）**：「这块（DispatcherServlet 处理链 / AOP 代理生成 / Spring 容器启动流程）我了解原理和它对外暴露的行为，但没有逐行读过框架源码，平时是按官方文档的语义在用。」——面试官要的是你**知道自己方案的边界**，而不是背源码。

---

## 8. 本篇自检

- [x] 以「逻辑」为主线，T1/T2 讲透，T3 源码不展开并附收口话术
- [x] 开篇 §0 给出技术栈白话版（Spring Boot / JDK21 / MVC / 三件套 / Advice / MDC / ApiResult / H2 各是干啥、为何在此用）与 12 词术语表，并在 §2/§3/§4/§5 首次出现处就近注解
- [x] 含组件架构图（§2.1）+ 请求流转时序图（§2.2，含失败分支）
- [x] 给出 5 个跨行业换皮场景，并解释「为什么不用更简单的方案」（§3 逐项对比）
- [x] 关联微 Demo `D1`，写明演示步骤、命令行版与关键代码对应文件（§4、§6）
- [x] 含简历稳妥写法、1~2 分钟口述提纲、L1/L2/L3 三层追问与防穿帮收口（§7）
