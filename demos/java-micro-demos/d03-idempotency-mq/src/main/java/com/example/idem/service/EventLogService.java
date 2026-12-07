package com.example.idem.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 演示事件时间线：只增不改，页面右上角「执行时间线」直接读它 */
@Service
public class EventLogService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JdbcTemplate jdbc;

    public EventLogService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void record(String kind, String result, String detail) {
        String safe = detail == null ? "" : (detail.length() > 190 ? detail.substring(0, 190) + "…" : detail);
        jdbc.update("INSERT INTO event_log (at, kind, result, detail) VALUES (?, ?, ?, ?)",
                LocalDateTime.now(), kind, result, safe);
    }

    public List<Map<String, Object>> recent(int limit) {
        int cap = Math.max(1, Math.min(limit, 100));
        return jdbc.query(
                "SELECT at, kind, result, detail FROM event_log ORDER BY id DESC",
                ps -> ps.setMaxRows(cap),
                (rs, i) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("time", rs.getTimestamp("at").toLocalDateTime().format(TIME));
                    row.put("kind", rs.getString("kind"));
                    row.put("result", rs.getString("result"));
                    row.put("detail", rs.getString("detail"));
                    return row;
                });
    }
}
