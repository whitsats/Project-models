package com.example.approval.service;

import com.example.approval.domain.Role;
import com.example.approval.domain.Ticket;
import com.example.approval.domain.UserAccount;
import com.example.approval.support.BizException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 三层权限，逐层缩圈：
 * ① 认证（你是谁，认不出来 401）→ ② RBAC 功能权限（角色能不能做这个动作，不行 403）
 * → ③ 行级数据权限（这条数据在不在你的范围里，不在 403 或干脆查不出来）。
 * 前两层靠角色，第三层必须落到 SQL 的 WHERE 上才真正有隔离效果。
 */
@Service
public class PermissionService {

    /** 功能权限表：权限点 → 拥有它的角色（真实项目存 DB 可配置，演示写常量） */
    private static final Map<String, Set<String>> FUNCTIONS = Map.of(
            "ticket:read", Set.of(Role.EMPLOYEE, Role.MANAGER, Role.FINANCE),
            "ticket:approve", Set.of(Role.MANAGER, Role.FINANCE),
            "audit:read", Set.of(Role.MANAGER, Role.FINANCE)
    );

    private final JdbcTemplate jdbc;

    public PermissionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // #anchor:authenticate
    /** ① 认证：能从登录态里解析出「人」才算进来（演示用请求头模拟，真实项目换成 JWT 解析） */
    public UserAccount authenticate(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw new BizException(401, "UNAUTHENTICATED", "未登录：请求头缺少 X-User-Id");
        }
        long userId;
        try {
            userId = Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException e) {
            throw new BizException(401, "UNAUTHENTICATED", "登录态无效：X-User-Id 格式非法");
        }
        List<UserAccount> found = jdbc.query(
                "SELECT id, name, role, dept_id FROM app_user WHERE id = ?",
                (rs, i) -> new UserAccount(rs.getLong("id"), rs.getString("name"),
                        rs.getString("role"), rs.getLong("dept_id")),
                userId);
        if (found.isEmpty()) {
            throw new BizException(401, "UNAUTHENTICATED", "登录态无效：用户不存在 " + userId);
        }
        return found.get(0);
    // #/anchor:authenticate
    }

    // #anchor:rbac
    /** ② RBAC：只看「这个角色有没有这个功能权限」，跟具体是哪一条数据无关 */
    public boolean hasFunction(UserAccount user, String permission) {
        return FUNCTIONS.getOrDefault(permission, Set.of()).contains(user.role());
    // #/anchor:rbac
    }

    /** ③ 行级数据权限：把「你能看哪些行」翻译成一段 SQL 条件，交给数据库执行（未知角色默认拒绝） */
    // #anchor:scope-filter
    public ScopeFilter scopeFilter(UserAccount user) {
        return switch (user.role()) {
            case Role.EMPLOYEE -> new ScopeFilter("t.owner_id = ?", List.of(user.id()), "owner_id = " + user.id());
            case Role.MANAGER -> new ScopeFilter("t.dept_id = ?", List.of(user.deptId()), "dept_id = " + user.deptId());
            case Role.FINANCE -> new ScopeFilter("1 = 1", List.of(), "全公司 · 无行过滤");
            default -> new ScopeFilter("1 = 0", List.of(), "未知角色 · 默认拒绝");
    // #/anchor:scope-filter
        };
    }

    /** 动作前再判一次「这条数据在不在你的范围里」：列表过滤是防护，动作校验才是拦截（未知角色默认拒绝） */
    public boolean canTouch(UserAccount user, long ownerId, long deptId) {
        return switch (user.role()) {
            case Role.EMPLOYEE -> ownerId == user.id();
            case Role.MANAGER -> deptId == user.deptId();
            case Role.FINANCE -> true;
            default -> false;
        };
    }

    public boolean canTouch(UserAccount user, Ticket ticket) {
        return canTouch(user, ticket.ownerId(), ticket.deptId());
    }

    /** SQL 片段 + 绑定参数 + 给人看的说明（页面要展示「现在到底用什么口径过滤」） */
    public record ScopeFilter(String sql, List<Object> params, String readable) {
    }
}
