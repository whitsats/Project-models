package com.example.approval.domain;

/** 角色常量：认证只回答「你是谁」，角色才回答「你能做哪些动作」 */
public final class Role {

    public static final String EMPLOYEE = "EMPLOYEE";
    public static final String MANAGER = "MANAGER";
    public static final String FINANCE = "FINANCE";

    private Role() {
    }
}
