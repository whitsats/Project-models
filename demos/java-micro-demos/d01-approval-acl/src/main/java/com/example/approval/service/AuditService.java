package com.example.approval.service;

import com.example.approval.web.TraceIdHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 审计留痕按「成功 / 拒绝」分两种事务边界：
 * ① 拒绝留痕（DENIED）走 REQUIRES_NEW 独立提交：主事务抛 403/409 会整体回滚，不独立提交就会把越权证据滚没；
 * ② 成功留痕（SUCCESS）与 reset 留痕随主事务同提交：业务状态与成功证据同成同败，不会留下「业务回滚但审计写成功」的幽灵记录。
 */
@Service
public class AuditService {

    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** 独立事务提交：专用于 DENIED（越权/非法流转），主事务回滚后仍保留证据 */
    // #anchor:audit-record
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(long userId, String userName, String action, long targetId, String result, String detail) {
        insertRow(userId, userName, action, targetId, result, detail);
    }

    /** 随当前事务提交：用于 SUCCESS（与业务 UPDATE 同成同败）及 RESET（避免 MySQL InnoDB 同表锁自死锁） */
    public void recordInCurrentTx(long userId, String userName, String action, long targetId, String result, String detail) {
        insertRow(userId, userName, action, targetId, result, detail);
    }

    private void insertRow(long userId, String userName, String action, long targetId, String result, String detail) {
        // 取当前请求的链路号：前端报错 → 搜这个号 → 找到这条审计
        String traceId = Optional.ofNullable(TraceIdHolder.current()).orElse("tr-system");
        String safeDetail = detail.length() > 250 ? detail.substring(0, 250) : detail;
        // 审计表只增不改（append-only），业务表怎么改都抹不掉这条
        jdbc.update("INSERT INTO audit_log (trace_id, user_id, user_name, action, target_id, result, detail, created_at)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                traceId, userId, userName, action, targetId, result, safeDetail, LocalDateTime.now());
    // #/anchor:audit-record
    }
}
