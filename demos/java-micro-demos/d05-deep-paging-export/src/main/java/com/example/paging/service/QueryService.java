package com.example.paging.service;

import com.example.paging.support.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 查询侧：深分页两种写法 + 索引失效三种条件，全部实测耗时 */
@Service
public class QueryService {

    private static final Logger log = LoggerFactory.getLogger(QueryService.class);
    private static final String[] ACTIONS = {"PAY", "REFUND", "LOGIN", "VIEW", "EXPORT"};

    private final JdbcTemplate jdbc;
    private final int seedRows;
    private volatile boolean ready;

    public QueryService(JdbcTemplate jdbc, @Value("${demo.seed-rows:1000020}") int seedRows) {
        this.jdbc = jdbc;
        this.seedRows = Math.max(1_000, Math.min(seedRows, 1_100_000));
    }

    // #anchor:offset
    /** OFFSET 深分页：数据库要先读出前 offset 行再丢掉，翻得越深越慢 */
    public Map<String, Object> offsetPage(int page, int size) {
        int offset = (page - 1) * size;
        long start = System.nanoTime();
        List<Map<String, Object>> rows = jdbc.query(
                "SELECT id, user_id, action, amount, created_at FROM log_record ORDER BY id LIMIT ? OFFSET ?",
                (rs, i) -> rowOf(rs), size, offset);
        long ms = (System.nanoTime() - start) / 1_000_000;
        Map<String, Object> body = base("offset", ms, rows);
        body.put("page", page);
        body.put("offset", offset);
        body.put("scannedHint", "先读出 " + offset + " 行再丢弃，翻页越深越慢");
        return body;
    }
    // #/anchor:offset

    // #anchor:keyset
    /** 游标（Keyset）分页：把「第几页」换成「上一页最后一条 id」，直接走主键定位 */
    public Map<String, Object> keysetPage(long lastId, int size) {
        long start = System.nanoTime();
        List<Map<String, Object>> rows = jdbc.query(
                "SELECT id, user_id, action, amount, created_at FROM log_record WHERE id > ? ORDER BY id LIMIT ?",
                (rs, i) -> rowOf(rs), lastId, size);
        long ms = (System.nanoTime() - start) / 1_000_000;
        Map<String, Object> body = base("keyset", ms, rows);
        body.put("cursorId", lastId);
        body.put("nextLastId", rows.isEmpty() ? null : rows.get(rows.size() - 1).get("id"));
        body.put("scannedHint", "从 id > " + lastId + " 直接定位，与翻到第几页无关");
        return body;
    }
    // #/anchor:keyset

    /** 索引失效：条件写法决定走索引还是全表扫描，判断依据是执行计划 + 实测耗时 */
    public Map<String, Object> indexDemo(String mode) {
        String sql;
        String label;
        String hint;
        // #anchor:index
        switch (mode) {
            case "leading-like" -> {
                sql = "SELECT COUNT(*) FROM log_record WHERE action LIKE '%PAY%'";
                label = "前导 % 模糊匹配";
                hint = "B+ 树无法定位起点，只能全表扫描";
            }
            case "function" -> {
                sql = "SELECT COUNT(*) FROM log_record WHERE YEAR(created_at) = 2026";
                label = "对索引列做函数运算";
                hint = "列被函数包住后索引失效，优化方式是改写为范围比较";
            }
            case "indexed-range" -> {
                sql = "SELECT COUNT(*) FROM log_record WHERE id BETWEEN 10000 AND 60000";
                label = "主键范围查询";
                hint = "范围落在索引上有序区间，直接定位";
            }
            default -> throw new BizException(400, "BAD_MODE",
                    "mode 只能是 leading-like / function / indexed-range");
        }
        // #/anchor:index
        // #anchor:index2
        long start = System.nanoTime();
        Integer matched = jdbc.queryForObject(sql, Integer.class);
        long ms = (System.nanoTime() - start) / 1_000_000;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", mode);
        body.put("label", label);
        body.put("hint", hint);
        body.put("ms", ms);
        body.put("matched", matched == null ? 0 : matched);
        body.put("plan", explain(sql));
        // #/anchor:index2
        return body;
    }

    public Map<String, Object> stats() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("rows", count());
        body.put("ready", ready);
        Runtime runtime = Runtime.getRuntime();
        body.put("heapUsedMb", Math.round((runtime.totalMemory() - runtime.freeMemory()) / 1024.0 / 1024.0));
        body.put("heapMaxMb", Math.round(runtime.maxMemory() / 1024.0 / 1024.0));
        return body;
    }

    public int count() {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM log_record", Integer.class);
        return n == null ? 0 : n;
    }

    public void requireReady() {
        if (!ready) {
            throw new BizException(503, "DATA_NOT_READY", "演示数据正在准备，请在页面显示就绪后重试");
        }
    }

    public void acceptExistingData() {
        ready = true;
    }

    /** 内存库初始化与手动重置共用。整表清空可避免逐行删除积累百万条回滚记录。 */
    public synchronized int reseed() {
        ready = false;
        jdbc.execute("TRUNCATE TABLE log_record");
        LocalDateTime base = LocalDateTime.now();
        int batchSize = 5_000;
        for (int from = 0; from < seedRows; from += batchSize) {
            int end = Math.min(from + batchSize, seedRows);
            int startIndex = from;
            jdbc.batchUpdate("INSERT INTO log_record (id, user_id, action, amount, created_at) VALUES (?, ?, ?, ?, ?)",
                    new BatchPreparedStatementSetter() {
                        @Override
                        public void setValues(PreparedStatement ps, int i) throws SQLException {
                            int seq = startIndex + i;
                            ps.setLong(1, seq + 1L);
                            ps.setLong(2, 1000 + (seq % 500));
                            ps.setString(3, ACTIONS[seq % ACTIONS.length]);
                            ps.setInt(4, 1 + (seq % 999));
                            ps.setTimestamp(5, Timestamp.valueOf(base.minusMinutes(seq)));
                        }

                        @Override
                        public int getBatchSize() {
                            return end - startIndex;
                        }
                    });
        }
        int actual = count();
        ready = true;
        log.info("log_record 已重建 {} 行", actual);
        return actual;
    }

    /** H2 / MySQL 都支持 EXPLAIN；拿不到就返回 null，页面只展示耗时 */
    private String explain(String sql) {
        try {
            List<Map<String, Object>> plan = jdbc.queryForList("EXPLAIN " + sql);
            String text = plan.stream()
                    .map(row -> row.size() == 1 ? String.valueOf(row.values().iterator().next()) : row.toString())
                    .collect(Collectors.joining("\n"));
            return text.length() > 400 ? text.substring(0, 400) + "…" : text;
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> base(String mode, long ms, List<Map<String, Object>> rows) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", mode);
        body.put("ms", ms);
        body.put("rowCount", rows.size());
        body.put("firstId", rows.isEmpty() ? null : rows.get(0).get("id"));
        body.put("lastId", rows.isEmpty() ? null : rows.get(rows.size() - 1).get("id"));
        body.put("rows", rows);
        return body;
    }

    private Map<String, Object> rowOf(ResultSet rs) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", rs.getLong("id"));
        row.put("userId", rs.getLong("user_id"));
        row.put("action", rs.getString("action"));
        row.put("amount", rs.getInt("amount"));
        row.put("createdAt", rs.getTimestamp("created_at").toLocalDateTime().toString().replace('T', ' '));
        return row;
    }
}
