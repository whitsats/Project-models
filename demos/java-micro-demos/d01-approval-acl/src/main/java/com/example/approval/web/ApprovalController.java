package com.example.approval.web;

import com.example.approval.domain.UserAccount;
import com.example.approval.service.ApprovalService;
import com.example.approval.service.PermissionService;
import com.example.approval.support.BizException;
import com.example.approval.web.dto.ApproveRequest;
import com.example.approval.web.vo.AuditVO;
import com.example.approval.web.vo.TicketVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Controller 只做三件事：取参数 → 认证出「人」→ 交给 service。
 * 业务校验、权限三层、状态机都不写在这里（这就是 M1 讲的「分层边界」）。
 */
@RestController
@RequestMapping("/api")
public class ApprovalController {

    private final PermissionService permission;
    private final ApprovalService approval;

    public ApprovalController(PermissionService permission, ApprovalService approval) {
        this.permission = permission;
        this.approval = approval;
    }

    /** 可切换的演示身份（真实项目里由登录系统 / 员工目录提供，前端不做角色下拉） */
    @GetMapping("/users")
    public ApiResult<List<Map<String, Object>>> users() {
        List<Map<String, Object>> list = ApprovalService.SWITCHABLE_USERS.stream()
                .map(u -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", u.id());
                    row.put("name", u.name());
                    row.put("role", u.role());
                    row.put("roleText", u.roleText());
                    row.put("deptId", u.deptId());
                    return row;
                })
                .toList();
        return ApiResult.ok(list);
    }

    // #anchor:tickets-list
    /** 单据列表：① 认证在这里做，②③ 两层校验由 service 决定「看得到哪些行」 */
    @GetMapping("/tickets")
    public ApiResult<List<TicketVO>> tickets(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        UserAccount user = permission.authenticate(userId);
        return ApiResult.ok(approval.list(user));
    }
    // #/anchor:tickets-list

    /** 审批：必须显式传入 decision（APPROVED / REJECTED），不隐式默认通过；越权与非法流转返回 403 / 409 并留痕 */
    @PostMapping("/tickets/{id}/approve")
    public ApiResult<TicketVO> approve(@RequestHeader(value = "X-User-Id", required = false) String userId,
                                       @PathVariable long id,
                                       @RequestBody(required = false) ApproveRequest request) {
        UserAccount user = permission.authenticate(userId);
        if (request == null) {
            throw new BizException(400, "BAD_DECISION", "缺少请求体，请显式传入 decision（APPROVED 或 REJECTED）");
        }
        return ApiResult.ok(approval.approve(id, request, user));
    }

    /** 审计留痕列表：演示为方便观察对所有角色开放；生产中审计查询本身就是敏感功能权限 */
    @GetMapping("/audit")
    public ApiResult<List<AuditVO>> audit(@RequestParam(defaultValue = "50") int limit) {
        return ApiResult.ok(approval.recentAudit(limit));
    }

    /** 三个角色的可见范围对比（同一套 SQL 口径，不同绑定参数） */
    @GetMapping("/scope-preview")
    public ApiResult<List<Map<String, Object>>> scopePreview() {
        return ApiResult.ok(approval.scopePreview());
    }

    /** 状态机和转移表，页面据此渲染，避免前端硬编码业务状态 */
    @GetMapping("/state-machine")
    public ApiResult<Map<String, Object>> stateMachine() {
        return ApiResult.ok(approval.stateMachineInfo());
    }

    /** 真实重置：清空审计、重建账号与单据，返回可演示的单据数 */
    @PostMapping("/reset")
    public ApiResult<Map<String, Object>> reset() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("tickets", approval.reset());
        return ApiResult.ok(body);
    }
}
