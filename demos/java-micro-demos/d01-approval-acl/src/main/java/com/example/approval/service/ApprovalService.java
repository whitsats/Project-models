package com.example.approval.service;

import com.example.approval.domain.Role;
import com.example.approval.domain.Ticket;
import com.example.approval.domain.UserAccount;
import com.example.approval.support.BizException;
import com.example.approval.web.dto.ApproveRequest;
import com.example.approval.web.vo.AuditVO;
import com.example.approval.web.vo.TicketVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 审批单的读、审、留痕。三层校验（认证 / RBAC / 行级）与状态机都在这条主链路上串起来 */
@Service
public class ApprovalService {

    private static final Logger log = LoggerFactory.getLogger(ApprovalService.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** 页面上可切换的三个演示身份（真实项目里由登录系统给出，前端不能自选角色） */
    public static final List<UserAccount> SWITCHABLE_USERS = List.of(
            new UserAccount(1001, "张小明", Role.EMPLOYEE, 10),
            new UserAccount(1002, "李主管", Role.MANAGER, 10),
            new UserAccount(1003, "王财务", Role.FINANCE, 90));

    /** 组织架构全量：另外两位只作为单据提交人出现，不用于切换登录 */
    private static final List<UserAccount> ORG_USERS = List.of(
            new UserAccount(1001, "张小明", Role.EMPLOYEE, 10),
            new UserAccount(1002, "李主管", Role.MANAGER, 10),
            new UserAccount(1003, "王财务", Role.FINANCE, 90),
            new UserAccount(2001, "王工", Role.EMPLOYEE, 10),
            new UserAccount(3001, "赵敏", Role.EMPLOYEE, 20));

    private static final Map<Long, String> DEPT_NAMES = Map.of(10L, "研发部", 20L, "市场部", 90L, "财务部");

    /** 四张种子单据：覆盖「本人 / 本部门 / 跨部门 / 已终态」四种可见性，正好用来做对比 */
    private static final List<Object[]> SEED_TICKETS = List.of(
            new Object[]{1L, "BX-2026-001", "差旅报销 · 上海客户拜访", 1001L, 10L, 3200, "PENDING"},
            new Object[]{2L, "CG-2026-002", "采购申请 · 研发部办公椅", 2001L, 10L, 8800, "PENDING"},
            new Object[]{3L, "SC-2026-003", "市场费用 · 渠道推广投放", 3001L, 20L, 56000, "PENDING"},
            new Object[]{4L, "BX-2026-004", "差旅报销 · 北京培训（已审样例）", 1001L, 10L, 1200, "APPROVED"});

    private final JdbcTemplate jdbc;
    private final PermissionService permission;
    private final TicketStateMachine stateMachine;
    private final AuditService auditService;

    public ApprovalService(JdbcTemplate jdbc, PermissionService permission,
                           TicketStateMachine stateMachine, AuditService auditService) {
        this.jdbc = jdbc;
        this.permission = permission;
        this.stateMachine = stateMachine;
        this.auditService = auditService;
    }

    // #anchor:scope-list
    /** 单据列表：同一张表，三个角色看到三份不同数据——因为过滤条件被拼进了 SQL 的 WHERE */
    public List<TicketVO> list(UserAccount viewer) {
        PermissionService.ScopeFilter scope = permission.scopeFilter(viewer);
        String sql = "SELECT t.*, u.name AS owner_name FROM ticket t JOIN app_user u ON u.id = t.owner_id"
                + " WHERE " + scope.sql() + " ORDER BY t.id";
        // 行级权限必须在数据库里生效：若改成「查全量再 Java 里 filter」，漏一个分支就是全量泄露
        return jdbc.query(sql, voMapper(viewer), scope.params().toArray());
    // #/anchor:scope-list
    }

    /**
     * 审批：四道关卡依次收口——RBAC 功能权限 → 行级数据权限 → 状态机转移表 → 条件更新兜底。
     * 任何一道被拦下都会先写一条 DENIED 审计，再抛出对应状态码。
     */
    @Transactional
    public TicketVO approve(long id, ApproveRequest request, UserAccount operator) {
        Ticket ticket = findTicket(id);
        String to = request.decision();
        if (!TicketStateMachine.APPROVED.equals(to) && !TicketStateMachine.REJECTED.equals(to)) {
            throw new BizException(400, "BAD_DECISION", "decision 只能是 APPROVED 或 REJECTED");
        }
        String event = TicketStateMachine.REJECTED.equals(to) ? "REJECT" : "APPROVE";
        log.info("收到审批请求 ticket={} 事件={} 当前状态={} 目标状态={} 操作人={}",
                id, event, ticket.status(), to, operator.name());

        // 第 2 层 RBAC：角色有没有「审批」这个功能权限（普通员工根本没有）
    // #anchor:approve-guards
        if (!permission.hasFunction(operator, "ticket:approve")) {
            recordAudit(operator, event, id, "DENIED",
                    "角色【" + operator.roleText() + "】无 ticket:approve 功能权限");
            throw new BizException(403, "ROLE_DENIED", "越权拦截：普通员工没有审批权限，仅主管 / 财务可审批");
        }
        // 第 3 层 行级数据权限：这张单在不在这位主管的部门范围里
        if (!permission.canTouch(operator, ticket)) {
            recordAudit(operator, event, id, "DENIED", "单据不在数据范围内（部门或提交人不匹配）");
            throw new BizException(403, "SCOPE_DENIED", "越权拦截：该单据不在你的数据范围内（主管只能审批本部门单据）");
        }
        // 状态机：查转移表。终态再点一次、或跳到不允许的状态，都算非法流转
        if (!stateMachine.canTransit(event, ticket.status(), to)) {
            recordAudit(operator, event, id, "DENIED",
                    "非法流转 " + ticket.status() + " → " + to);
            throw new BizException(409, "STATE_ILLEGAL", "非法流转：单据当前为【"
                    + stateMachine.text(ticket.status()) + "】，不能再改成【" + stateMachine.text(to) + "】");
        }
        // 兜底：把旧状态写进 WHERE，两个主管同时点「通过」时只有一个能改成功（防重复提交）
        int rows = jdbc.update("UPDATE ticket SET status = ?, version = version + 1 WHERE id = ? AND status = ?",
                to, id, ticket.status());
        if (rows == 0) {
            recordAudit(operator, event, id, "DENIED", "条件更新失败：状态已被他人抢先变更");
            throw new BizException(409, "STATE_CHANGED", "这张单据刚被别人处理过，请刷新后重试");
        }
        String reason = request.reason() == null || request.reason().isBlank() ? "（未填写意见）" : request.reason();
        // 成功留痕与业务 UPDATE 同事务提交：若提交失败整体回滚，绝不留下「假成功」幽灵审计
        auditService.recordInCurrentTx(operator.id(), operator.name(), event, id, "SUCCESS",
                stateMachine.text(ticket.status()) + " → " + stateMachine.text(to) + "；审批意见：" + reason);
    // #/anchor:approve-guards
        log.info("审批完成 ticket={} {} -> {} 操作人={}", id, ticket.status(), to, operator.name());
        return list(operator).stream().filter(v -> v.id() == id).findFirst().orElseThrow();
    }

    /** 审计留痕：谁（user）、何时（created_at）、对哪张单（target_id）、做了什么（result / detail）、对应哪条日志（trace_id） */
    public List<AuditVO> recentAudit(int limit) {
        int cap = Math.max(1, Math.min(limit, 200));
        return jdbc.query(
                "SELECT trace_id, user_name, action, target_id, result, detail, created_at"
                        + " FROM audit_log ORDER BY id DESC",
                ps -> ps.setMaxRows(cap),
                (rs, i) -> new AuditVO(
                        rs.getTimestamp("created_at").toLocalDateTime().format(TIME),
                        rs.getString("trace_id"), rs.getString("user_name"), rs.getString("action"),
                        rs.getLong("target_id"), rs.getString("result"), rs.getString("detail")));
    }

    /** 三个角色的可见范围对比：同一套 SQL 口径，只是绑定参数不同（页面用来做「行级隔离」对照表） */
    public List<Map<String, Object>> scopePreview() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (UserAccount user : SWITCHABLE_USERS) {
            PermissionService.ScopeFilter scope = permission.scopeFilter(user);
            List<Long> ids = jdbc.queryForList(
                    "SELECT t.id FROM ticket t WHERE " + scope.sql() + " ORDER BY id",
                    Long.class, scope.params().toArray());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("userId", user.id());
            row.put("name", user.name());
            row.put("roleText", user.roleText());
            row.put("filter", "WHERE " + scope.readable());
            row.put("count", ids.size());
            row.put("ids", ids);
            rows.add(row);
        }
        return rows;
    }

    /** 状态机信息：转移表 + 中文状态名 + 终态，前端据此画图，不在页面里硬编码业务状态 */
    public Map<String, Object> stateMachineInfo() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("statusText", stateMachine.statusText());
        info.put("terminal", List.of(TicketStateMachine.APPROVED, TicketStateMachine.REJECTED));
        info.put("transitions", stateMachine.table().stream()
                .map(t -> Map.of("event", t.event(), "from", t.from(), "to", t.to()))
                .toList());
        return info;
    }

    /** 重置演示数据（POST /api/reset 与启动初始化共用，保证每次课堂开局完全一致） */
    @Transactional
    public int reset() {
        jdbc.update("DELETE FROM audit_log");
        jdbc.update("DELETE FROM ticket");
        jdbc.update("DELETE FROM app_user");
        for (UserAccount user : ORG_USERS) {
            jdbc.update("INSERT INTO app_user (id, name, role, dept_id) VALUES (?, ?, ?, ?)",
                    user.id(), user.name(), user.role(), user.deptId());
        }
        for (Object[] ticket : SEED_TICKETS) {
            jdbc.update("INSERT INTO ticket (id, code, title, owner_id, dept_id, amount, status, version)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, 0)", ticket);
        }
        // RESET 紧跟在同一事务的 DELETE audit_log 之后，必须复用当前事务，避免切到真 MySQL 时 REQUIRES_NEW 触发 InnoDB 间隙锁自死锁
        auditService.recordInCurrentTx(0L, "系统", "RESET", 0L, "SUCCESS",
                "演示数据重置：5 个组织账号（3 个可切换登录）+ 4 张单据，审计清空");
        return countTickets();
    }

    /** 拒绝留痕写入：独立事务（REQUIRES_NEW）提交，主事务抛 403/409 回滚后越权证据不丢失 */
    public void recordAudit(UserAccount operator, String action, long targetId, String result, String detail) {
        auditService.record(operator.id(), operator.name(), action, targetId, result, detail);
    }

    private Ticket findTicket(long id) {
        List<Ticket> found = jdbc.query(
                "SELECT id, code, title, owner_id, dept_id, amount, status FROM ticket WHERE id = ?",
                (rs, i) -> new Ticket(rs.getLong("id"), rs.getString("code"), rs.getString("title"),
                        rs.getLong("owner_id"), rs.getLong("dept_id"), rs.getInt("amount"), rs.getString("status")),
                id);
        if (found.isEmpty()) {
            throw new BizException(404, "TICKET_NOT_FOUND", "单据不存在：" + id);
        }
        return found.get(0);
    }

    /** Entity → VO：在这里一次性把内部字段（owner_id / version）换成前端该看的字段 */
    private RowMapper<TicketVO> voMapper(UserAccount viewer) {
        return (rs, i) -> {
            String status = rs.getString("status");
            long deptId = rs.getLong("dept_id");
            boolean canApprove = permission.hasFunction(viewer, "ticket:approve")
                    && permission.canTouch(viewer, rs.getLong("owner_id"), deptId)
                    && !stateMachine.isTerminal(status);
            return new TicketVO(rs.getLong("id"), rs.getString("code"), rs.getString("title"),
                    rs.getString("owner_name"), DEPT_NAMES.getOrDefault(deptId, "部门" + deptId),
                    rs.getInt("amount"), status, stateMachine.text(status), canApprove);
        };
    }

    private int countTickets() {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM ticket", Integer.class);
        return count == null ? 0 : count;
    }
}
