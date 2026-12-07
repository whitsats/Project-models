package com.example.idem.service;

import com.example.idem.support.BizException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 耗时异步任务：提交时用幂等键挡住重复提交，执行时用「旧状态写进 WHERE」保证不越级、不重复跑。
 */
@Service
public class TaskService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JdbcTemplate jdbc;
    private final EventLogService eventLog;

    public TaskService(JdbcTemplate jdbc, EventLogService eventLog) {
        this.jdbc = jdbc;
        this.eventLog = eventLog;
    }

    /** 重复提交同一个任务（用户连点 / 网关重试）只创建一次，返回同一个 taskNo */
    public Map<String, Object> create(String taskNo, String idemKey) {
        try {
            jdbc.update("INSERT INTO async_task (task_no, status, progress, idem_key, updated_at)"
                    + " VALUES (?, 'CREATED', 0, ?, ?)", taskNo, idemKey, LocalDateTime.now());
        } catch (DuplicateKeyException e) {
            Map<String, Object> existed = findByTaskNo(taskNo);
            if (existed == null || !idemKey.equals(existed.get("idemKey"))) {
                throw new BizException(409, "IDEM_CONFLICT", "任务号已存在，或幂等键已用于其他任务");
            }
            eventLog.record("TASK", "DUPLICATE", "任务幂等键 " + idemKey + " 重复，返回已有任务 " + taskNo);
            return taskResult(false, existed);
        }
        eventLog.record("TASK", "APPLIED", "任务已受理 " + taskNo + "（CREATED）");
        return taskResult(true, findByTaskNo(taskNo));
    }

    // #anchor:task
    /** 任务推进：每一步都把「期望的旧状态」写进 WHERE，重复执行不会越级也不会重复跑 */
    public Map<String, Object> run(String taskNo) {
        Map<String, Object> task = findByTaskNo(taskNo);
        if (task == null) {
            throw new BizException(404, "TASK_NOT_FOUND", "任务不存在：" + taskNo);
        }
        String status = String.valueOf(task.get("status"));
        int rows = 0;
        String next = status;
        if ("CREATED".equals(status)) {
            rows = jdbc.update("UPDATE async_task SET status = 'RUNNING', progress = 50, updated_at = ?"
                    + " WHERE task_no = ? AND status = 'CREATED'", LocalDateTime.now(), taskNo);
            next = "RUNNING";
        } else if ("RUNNING".equals(status)) {
            rows = jdbc.update("UPDATE async_task SET status = 'DONE', progress = 100, updated_at = ?"
                    + " WHERE task_no = ? AND status = 'RUNNING'", LocalDateTime.now(), taskNo);
            next = "DONE";
        }
        eventLog.record("TASK", rows == 1 ? "APPLIED" : "NOOP",
                rows == 1 ? taskNo + " 推进到 " + next : taskNo + " 已是终态，重复执行被幂等拦下");
        Map<String, Object> body = taskResult(rows == 1, findByTaskNo(taskNo));
        body.put("transitioned", rows == 1);
        return body;
    }
    // #/anchor:task

    public List<Map<String, Object>> list() {
        return jdbc.query("SELECT task_no, status, progress, idem_key, updated_at FROM async_task ORDER BY id DESC",
                (rs, i) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("taskNo", rs.getString("task_no"));
                    row.put("status", rs.getString("status"));
                    row.put("progress", rs.getInt("progress"));
                    row.put("idemKey", rs.getString("idem_key"));
                    row.put("updatedAt", rs.getTimestamp("updated_at").toLocalDateTime().format(TIME));
                    return row;
                });
    }

    private Map<String, Object> findByTaskNo(String taskNo) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT task_no, status, progress, idem_key, updated_at FROM async_task WHERE task_no = ?", taskNo);
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> raw = rows.get(0);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("taskNo", raw.get("task_no"));
        row.put("status", raw.get("status"));
        row.put("progress", raw.get("progress"));
        row.put("idemKey", raw.get("idem_key"));
        return row;
    }

    private Map<String, Object> taskResult(boolean applied, Map<String, Object> task) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("applied", applied);
        body.put("task", task);
        return body;
    }
}
