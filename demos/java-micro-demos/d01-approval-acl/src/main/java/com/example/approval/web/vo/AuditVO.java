package com.example.approval.web.vo;

/** 审计留痕的展示对象：谁、什么时间、对哪张单、做了什么、结果如何、对应哪条日志（traceId） */
public record AuditVO(String time, String traceId, String userName, String action,
                      long targetId, String result, String detail) {
}
