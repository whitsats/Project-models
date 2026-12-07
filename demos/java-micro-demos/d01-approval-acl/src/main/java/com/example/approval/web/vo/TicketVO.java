package com.example.approval.web.vo;

/**
 * VO：只装「这个角色该看到的字段」。
 * canApprove 是后端算好告诉前端的「体验位」——按钮亮不亮由它决定，但真正的拦截仍在后端。
 */
public record TicketVO(long id, String code, String title, String ownerName, String deptName,
                       int amount, String status, String statusText, boolean canApprove) {
}
