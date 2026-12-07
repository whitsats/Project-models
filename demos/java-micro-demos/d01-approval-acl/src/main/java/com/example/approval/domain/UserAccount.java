package com.example.approval.domain;

/** 登录用户（演示用固定账号；真实项目由 JWT / 会话解析出来，绝不是前端传什么就信什么） */
public record UserAccount(long id, String name, String role, long deptId) {

    /** 给页面看的中文角色名，避免前端维护一张角色字典 */
    public String roleText() {
        return switch (role) {
            case Role.EMPLOYEE -> "普通员工";
            case Role.MANAGER -> "主管";
            case Role.FINANCE -> "财务";
            default -> role;
        };
    }
}
