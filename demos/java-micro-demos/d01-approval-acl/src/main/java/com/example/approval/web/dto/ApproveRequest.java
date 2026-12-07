package com.example.approval.web.dto;

/** DTO：只承接「前端传进来的字段」，不做业务判断，也不当数据库实体用（三个身份各管一段） */
public record ApproveRequest(String decision, String reason) {
}
