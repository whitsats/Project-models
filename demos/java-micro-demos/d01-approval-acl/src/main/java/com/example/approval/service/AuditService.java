package com.example.approval.service;

import com.example.approval.web.TraceIdHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * 审计留痕单独一个服务，关键是 REQUIRES_NEW：
 * 业务主事务里抛了 403 / 409 会整体回滚，如果留痕和业务同事务，那条「谁试图越权」的记录会被一起回滚掉——
 * 于是最该被查到的证据消失了。所以留痕必须在自己独立的事务里提交。
 */
@Service
public class AuditService {

    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(long userId, String userName, String action, long targetId, String result, String detail) {
        insertRow(userId, userName, action, targetId, result, detail);
    }

    /** 随当前事务写入（用于 reset 清表后立即记一条 RESET，避免 MySQL InnoDB 下与 DELETE audit_log 自锁） */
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
    }
}
