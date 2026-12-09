/* 由 tools/gen-code-anchors.mjs 生成，请勿手改：行号与源码逐字对应 */
window.DEMO_CODE = {
  "layered": {
    "title": "① 工程分层",
    "file": "web/ApprovalController.java · L57–L62",
    "note": "Controller 接请求、识别当前用户，再调用服务层。返回的是单据展示对象 TicketVO，内部字段留在服务层。",
    "lines": [
      {
        "n": 57,
        "t": "    /** 单据列表：① 认证在这里做，②③ 两层校验由 service 决定「看得到哪些行」 */",
        "c": "// 读接口和写接口走同一套分层，不要只给写接口分层",
        "hl": "ok"
      },
      {
        "n": 58,
        "t": "    @GetMapping(\"/tickets\")",
        "c": "// 声明访问列表的 HTTP 路由",
        "hl": "ok"
      },
      {
        "n": 59,
        "t": "    public ApiResult<List<TicketVO>> tickets(@RequestHeader(value = \"X-User-Id\", required = false) String userId) {",
        "c": "// 返回 VO 而不是 Entity：字段边界就是安全边界",
        "hl": "ok"
      },
      {
        "n": 60,
        "t": "        UserAccount user = permission.authenticate(userId);",
        "c": "// ① 认证：认不出人 → 401，后面两层根本走不到",
        "hl": "ok"
      },
      {
        "n": 61,
        "t": "        return ApiResult.ok(approval.list(user));",
        "c": "// ②③ 交给 service：SQL 过滤、状态机、留痕都在这一层背后",
        "hl": "ok"
      },
      {
        "n": 62,
        "t": "    }",
        "c": ""
      }
    ]
  },
  "rbac": {
    "title": "② 认证与 RBAC",
    "file": "service/PermissionService.java · L37–L56 · service/PermissionService.java · L61–L63",
    "note": "认证先确认用户身份。缺凭证、格式非法或查无此人都返回 401。RBAC 再查角色有没有审批功能权限，审批范围由后面的行级检查决定。",
    "lines": [
      {
        "n": 37,
        "t": "    /** ① 认证：能从登录态里解析出「人」才算进来（演示用请求头模拟，真实项目换成 JWT 解析） */",
        "c": "// 认证的产出是一个「用户对象」，不是一句 boolean"
      },
      {
        "n": 38,
        "t": "    public UserAccount authenticate(String userIdHeader) {",
        "c": "// 真实项目这里解析 JWT / Session，绝不能信前端传的角色"
      },
      {
        "n": 39,
        "t": "        if (userIdHeader == null || userIdHeader.isBlank()) {",
        "c": "// 没带凭证 = 未登录"
      },
      {
        "n": 40,
        "t": "            throw new BizException(401, \"UNAUTHENTICATED\", \"未登录：请求头缺少 X-User-Id\");",
        "c": "// 401：先证明你是谁，再谈你能干什么",
        "hl": "bad"
      },
      {
        "n": 44,
        "t": "            userId = Long.parseLong(userIdHeader.trim());",
        "c": "// 先做类型校验：非法字符串必须拦成 401，绝不能透传给 SQL 报 500",
        "hl": "bad"
      },
      {
        "n": 46,
        "t": "            throw new BizException(401, \"UNAUTHENTICATED\", \"登录态无效：X-User-Id 格式非法\");",
        "c": "// 坏凭证归调用方问题（401），不该算服务端故障",
        "hl": "bad"
      },
      {
        "n": 53,
        "t": "        if (found.isEmpty()) {",
        "c": "// 带了凭证但查不到人（过期 / 伪造）"
      },
      {
        "n": 56,
        "t": "        return found.get(0);",
        "c": "// 认证通过：拿到 id / 角色 / 部门，后两层全靠这三个字段",
        "hl": "ok"
      },
      {
        "divider": "service/PermissionService.java · L61–L63 · 角色功能权限"
      },
      {
        "n": 61,
        "t": "    /** ② RBAC：只看「这个角色有没有这个功能权限」，跟具体是哪一条数据无关 */",
        "c": "// 关键点：RBAC 不关心数据，只关心动作"
      },
      {
        "n": 62,
        "t": "    public boolean hasFunction(UserAccount user, String permission) {",
        "c": "// 权限点形如 ticket:approve，由「角色-权限」表决定"
      },
      {
        "n": 63,
        "t": "        return FUNCTIONS.getOrDefault(permission, Set.of()).contains(user.role());",
        "c": "// 普通员工不在 ticket:approve 的集合里 → 403 ROLE_DENIED",
        "hl": "ok"
      }
    ]
  },
  "scope": {
    "title": "③ 行级权限",
    "file": "service/ApprovalService.java · L67–L73 · service/PermissionService.java · L69–L74",
    "note": "行级权限只有一句话：把它翻译成 SQL 的 WHERE，让数据库只返回这个角色能看的行。同时遵守最小权限原则（fail-closed）：未知角色默认走 1 = 0 拒绝，绝不能 default 放行全公司。",
    "lines": [
      {
        "n": 67,
        "t": "    /** 单据列表：同一张表，三个角色看到三份不同数据——因为过滤条件被拼进了 SQL 的 WHERE */",
        "c": "// 注意：不是三套 SQL，是一套 SQL + 三种过滤口径"
      },
      {
        "n": 68,
        "t": "    public List<TicketVO> list(UserAccount viewer) {",
        "c": "// viewer 决定「看得到哪些行」"
      },
      {
        "n": 69,
        "t": "        PermissionService.ScopeFilter scope = permission.scopeFilter(viewer);",
        "c": "// 拿到「SQL 片段 + 绑定参数」，参数化防止注入",
        "hl": "ok"
      },
      {
        "n": 71,
        "t": "                + \" WHERE \" + scope.sql() + \" ORDER BY t.id\";",
        "c": "// 过滤条件进了 WHERE：数据库层就看不到越权行",
        "hl": "ok"
      },
      {
        "n": 73,
        "t": "        return jdbc.query(sql, voMapper(viewer), scope.params().toArray());",
        "c": "// 返回的 VO 里 canApprove 已经算好，前端只负责渲染"
      },
      {
        "divider": "service/PermissionService.java · L69–L74 · 行过滤条件"
      },
      {
        "n": 69,
        "t": "    public ScopeFilter scopeFilter(UserAccount user) {",
        "c": "// 三种角色显式枚举 + 未知角色默认拒绝"
      },
      {
        "n": 71,
        "t": "            case Role.EMPLOYEE -> new ScopeFilter(\"t.owner_id = ?\", List.of(user.id()), \"owner_id = \" + user.id());",
        "c": "// 员工：只看提交人是自己的单（t. 是表别名，避免和用户表同名列撞车）",
        "hl": "ok"
      },
      {
        "n": 72,
        "t": "            case Role.MANAGER -> new ScopeFilter(\"t.dept_id = ?\", List.of(user.deptId()), \"dept_id = \" + user.deptId());",
        "c": "// 主管：只看本部门（跨部门就查不出来）",
        "hl": "ok"
      },
      {
        "n": 73,
        "t": "            case Role.FINANCE -> new ScopeFilter(\"1 = 1\", List.of(), \"全公司 · 无行过滤\");",
        "c": "// 财务：显式声明全公司可见，绝不靠 default 顺带放行"
      },
      {
        "n": 74,
        "t": "            default -> new ScopeFilter(\"1 = 0\", List.of(), \"未知角色 · 默认拒绝\");",
        "c": "// Fail-Closed 兜底：新增角色或脏数据默认零可见，防止全库泄露",
        "hl": "bad"
      }
    ]
  },
  "machine": {
    "title": "④ 状态机",
    "file": "service/TicketStateMachine.java · L20–L26 · service/TicketStateMachine.java · L34–L38 · service/TicketStateMachine.java · L50–L53",
    "note": "转移表列出允许的事件、起点和终点。查表决定这次操作能否执行。已通过和已驳回没有出边，重复点审批会收到 409。",
    "lines": [
      {
        "n": 20,
        "t": "    /** 一行 = 一条合法流转：走哪个事件、从哪个状态、到哪个状态 */",
        "c": "// 业务规则写成数据，而不是写成 if/else 散落在各处"
      },
      {
        "n": 21,
        "t": "    public record Transition(String event, String from, String to) {",
        "c": "// 一条流转 = 事件 + 起点 + 终点"
      },
      {
        "n": 24,
        "t": "    private static final List<Transition> TABLE = List.of(",
        "c": "// 调整现有动作的合法流转只改这张表；新增独立动作（如撤回）仍需补入口与权限点",
        "hl": "ok"
      },
      {
        "n": 25,
        "t": "            new Transition(\"APPROVE\", PENDING, APPROVED),",
        "c": "// 待审批 --通过--> 已通过",
        "hl": "ok"
      },
      {
        "n": 26,
        "t": "            new Transition(\"REJECT\", PENDING, REJECTED)",
        "c": "// 待审批 --驳回(REJECT)--> 已驳回（注意：已通过/已驳回没有出边 = 终态）",
        "hl": "ok"
      },
      {
        "divider": "service/TicketStateMachine.java · L34–L38 · 查表判断"
      },
      {
        "n": 35,
        "t": "    public boolean canTransit(String event, String from, String to) {",
        "c": "// 唯一的判断入口，业务代码只调它"
      },
      {
        "n": 36,
        "t": "        return TABLE.stream().anyMatch(t ->",
        "c": "// 查表命中 = 合法；没命中 = 非法流转（409）",
        "hl": "ok"
      },
      {
        "n": 37,
        "t": "                t.event().equals(event) && t.from().equals(from) && t.to().equals(to));",
        "c": "// 事件、旧状态和目标状态都要与同一条规则匹配",
        "hl": "ok"
      },
      {
        "n": 38,
        "t": "    }",
        "c": "// 查表结束，交给业务层决定继续审批还是拒绝"
      },
      {
        "divider": "service/TicketStateMachine.java · L50–L53 · 终态判断"
      },
      {
        "n": 51,
        "t": "    public boolean isTerminal(String status) {",
        "c": "// 终态判断也来自同一张表，保证前后端口径一致"
      },
      {
        "n": 52,
        "t": "        return TABLE.stream().noneMatch(t -> t.from().equals(status));",
        "c": "// 没有任何出边 = 终态，进来就出不去",
        "hl": "ok"
      }
    ]
  },
  "guard": {
    "title": "⑤ 审批闸门",
    "file": "service/ApprovalService.java · L94–L121",
    "note": "按角色功能、数据范围、状态机、条件更新四步拦截。拒绝审计独立提交，主事务失败也会留痕。成功审计随主事务提交。",
    "lines": [
      {
        "n": 94,
        "t": "        if (!permission.hasFunction(operator, \"ticket:approve\")) {",
        "c": "// 关卡②RBAC：角色没有审批功能权限（员工点审批走到这）",
        "hl": "bad"
      },
      {
        "n": 95,
        "t": "            recordAudit(operator, event, id, \"DENIED\",",
        "c": "// 拒绝留痕走 REQUIRES_NEW 独立事务：主事务抛异常回滚也不丢证据"
      },
      {
        "n": 97,
        "t": "            throw new BizException(403, \"ROLE_DENIED\", \"越权拦截：普通员工没有审批权限，仅主管 / 财务可审批\");",
        "c": "// 403 ROLE_DENIED → 由全局异常处理器统一翻译",
        "hl": "bad"
      },
      {
        "n": 100,
        "t": "        if (!permission.canTouch(operator, ticket)) {",
        "c": "// 关卡③行级：有审批权限，但这张单不在你的数据范围里",
        "hl": "bad"
      },
      {
        "n": 102,
        "t": "            throw new BizException(403, \"SCOPE_DENIED\", \"越权拦截：该单据不在你的数据范围内（主管只能审批本部门单据）\");",
        "c": "// 403 SCOPE_DENIED → 主管点跨部门单就是走这条",
        "hl": "bad"
      },
      {
        "n": 105,
        "t": "        if (!stateMachine.canTransit(event, ticket.status(), to)) {",
        "c": "// 关卡④状态机：按 APPROVE/REJECT 事件查表，终态再点直接 409",
        "hl": "ok"
      },
      {
        "n": 112,
        "t": "        int rows = jdbc.update(\"UPDATE ticket SET status = ?, version = version + 1 WHERE id = ? AND status = ?\",",
        "c": "// 兜底：把旧状态写进 WHERE，并发下只有一个人能改成功",
        "hl": "ok"
      },
      {
        "n": 113,
        "t": "                to, id, ticket.status());",
        "c": "// 影响行数 1 = 我抢到了；0 = 别人抢先处理了"
      },
      {
        "n": 114,
        "t": "        if (rows == 0) {",
        "c": "// 重复提交 / 并发审批的最后一道兜底"
      },
      {
        "n": 116,
        "t": "            throw new BizException(409, \"STATE_CHANGED\", \"这张单据刚被别人处理过，请刷新后重试\");",
        "c": "// 409：状态已被改，别让用户以为是自己操作失败"
      },
      {
        "n": 120,
        "t": "        auditService.recordInCurrentTx(operator.id(), operator.name(), event, id, \"SUCCESS\",",
        "c": "// 成功留痕必须随主事务同提交：业务回滚绝不能留假成功审计",
        "hl": "ok"
      },
      {
        "n": 121,
        "t": "                stateMachine.text(ticket.status()) + \" → \" + stateMachine.text(to) + \"；审批意见：\" + reason);",
        "c": "// 存中文文案，审计表给业务和审计同事看，不存枚举值"
      }
    ]
  },
  "audit": {
    "title": "⑥ 留痕与链路号",
    "file": "service/AuditService.java · L28–L45 · web/TraceIdFilter.java · L30–L38",
    "note": "审计记录谁在何时对哪一张单做了什么、结果如何，并用 traceId 串起日志。拒绝记录独立提交，成功记录与业务更新一同提交。",
    "lines": [
      {
        "n": 28,
        "t": "    @Transactional(propagation = Propagation.REQUIRES_NEW)",
        "c": "// 拒绝留痕（DENIED）专用：主事务回滚了，越权证据仍独立提交",
        "hl": "ok"
      },
      {
        "n": 29,
        "t": "    public void record(long userId, String userName, String action, long targetId, String result, String detail) {",
        "c": "// 403 / 409 拦截前调它，确保拒绝尝试必落库"
      },
      {
        "n": 34,
        "t": "    public void recordInCurrentTx(long userId, String userName, String action, long targetId, String result, String detail) {",
        "c": "// 成功留痕（SUCCESS）与业务 UPDATE 同事务：同成同败，绝不留假成功",
        "hl": "ok"
      },
      {
        "n": 40,
        "t": "        String traceId = Optional.ofNullable(TraceIdHolder.current()).orElse(\"tr-system\");",
        "c": "// 取当前请求的链路号：前端报错 → 搜这个号 → 找到这条审计",
        "hl": "ok"
      },
      {
        "n": 43,
        "t": "        jdbc.update(\"INSERT INTO audit_log (trace_id, user_id, user_name, action, target_id, result, detail, created_at)\"",
        "c": "// 审计表只增不改（append-only），业务表怎么改都抹不掉这条"
      },
      {
        "n": 45,
        "t": "                traceId, userId, userName, action, targetId, result, safeDetail, LocalDateTime.now());",
        "c": "// 落库，页面每操作一次就刷新一次列表",
        "hl": "ok"
      },
      {
        "divider": "web/TraceIdFilter.java · L30–L38 · 链路号从哪来"
      },
      {
        "n": 30,
        "t": "        String traceId = \"tr-\" + UUID.randomUUID().toString().substring(0, 8);",
        "c": "// 每个请求一个号，短到人眼能念出来（tr-3f9a1c02）"
      },
      {
        "n": 31,
        "t": "        MDC.put(TraceIdHolder.KEY, traceId);",
        "c": "// 放进 MDC：日志格式里的 %X{traceId} 自动带上，不用每行手拼",
        "hl": "ok"
      },
      {
        "n": 33,
        "t": "            http.setHeader(\"X-Trace-Id\", traceId);",
        "c": "// 回写响应头：前端 / 客服报错时直接念这个号"
      },
      {
        "n": 38,
        "t": "            MDC.remove(TraceIdHolder.KEY);",
        "c": "// finally 里必须清：线程池复用时否则会串号",
        "hl": "bad"
      }
    ]
  }
};
