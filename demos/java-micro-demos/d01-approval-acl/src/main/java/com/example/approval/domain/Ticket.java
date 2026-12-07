package com.example.approval.domain;

/**
 * Entity：和 ticket 表一一对应，只在 service / DAO 内部流转。
 * 铁律：Entity 绝不直接返回给前端（会把 owner_id、version 这类内部字段泄露出去）。
 */
public record Ticket(long id, String code, String title, long ownerId, long deptId, int amount, String status) {
}
