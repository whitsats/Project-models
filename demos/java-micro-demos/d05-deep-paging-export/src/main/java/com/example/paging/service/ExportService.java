package com.example.paging.service;

import com.example.paging.support.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 导出：提交任务立刻返回，后台线程分批把结果写成 CSV；前端轮询进度、完成后下载。
 * 两种模式对比：流式只持有一批，内存模式一次装全量。
 */
@Service
public class ExportService {

    private static final Logger log = LoggerFactory.getLogger(ExportService.class);
    private static final int STREAM_BATCH = 5_000;

    private final JdbcTemplate jdbc;
    private final QueryService queries;
    private final Path dir;
    private final Map<String, ExportTask> tasks = new ConcurrentHashMap<>();
    private final AtomicInteger seq = new AtomicInteger();
    private final ExecutorService pool = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "export-worker");
        thread.setDaemon(true);
        return thread;
    });

    public ExportService(JdbcTemplate jdbc, QueryService queries) {
        this.jdbc = jdbc;
        this.queries = queries;
        try {
            this.dir = Files.createTempDirectory("d05-exports-");
        } catch (IOException e) {
            throw new IllegalStateException("无法创建导出目录", e);
        }
    }

    public static class ExportTask {
        final String id;
        final String mode;
        final int total;
        volatile String status = "QUEUED";
        volatile int processed;
        volatile long elapsedMs;
        volatile double peakMb;
        volatile Path file;
        volatile String error;
        volatile LocalDateTime createdAt = LocalDateTime.now();

        ExportTask(String id, String mode, int total) {
            this.id = id;
            this.mode = mode;
            this.total = total;
        }
    }

    // #anchor:task
    /** 异步导出：提交后立刻返回 taskId，真正的导出在后台线程里分批跑 */
    public synchronized Map<String, Object> start(int rows, String mode) {
        queries.requireReady();
        if (rows > queries.count()) {
            throw new BizException(400, "EXPORT_ROWS_UNAVAILABLE", "请求行数超过当前演示数据量");
        }
        String id = "EXP-" + seq.incrementAndGet();
        ExportTask task = new ExportTask(id, mode, rows);
        tasks.put(id, task);
        pool.submit(() -> run(task));
        return snapshot(task);
    }
    // #/anchor:task

    /** 成功状态只在 CSV 已关闭且行数核对通过后发布 */
    private void run(ExportTask task) {
        long start = System.currentTimeMillis();
        task.status = "RUNNING";
        Path path = dir.resolve(task.id + ".csv");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write("id,user_id,action,amount,created_at\n");
                writeRows(task, writer);
            }
            if (task.processed != task.total) {
                throw new IOException("只读到 " + task.processed + " 行，预期 " + task.total + " 行");
            }
            task.file = path;
        } catch (Exception e) {
            task.error = "导出未完成：" + e.getMessage();
            log.warn("导出失败 {}：{}", task.id, e.getMessage());
            try {
                Files.deleteIfExists(path);
            } catch (IOException cleanup) {
                log.warn("无法清理导出 {} 的临时文件", task.id, cleanup);
            }
        } finally {
            task.elapsedMs = System.currentTimeMillis() - start;
            task.status = task.file == null ? "FAILED" : "DONE";
        }
    }

    private void writeRows(ExportTask task, BufferedWriter writer) throws IOException {
        if ("memory".equals(task.mode)) {
            // #anchor:export
            // 反例：一次把全量装进 List，行数越大，占用越高
            List<Map<String, Object>> all = jdbc.query(
                    "SELECT id, user_id, action, amount, created_at FROM log_record ORDER BY id LIMIT ?",
                    (rs, i) -> rowOf(rs), task.total);
            // 按每行对象约 220 字节估算，页面用同一口径对照
            task.peakMb = estimatedRowMb(all.size());
            int written = 0;
            for (Map<String, Object> row : all) {
                writeRow(writer, row);
                task.processed = ++written;
            }
            // #/anchor:export
        } else {
            // #anchor:export2
            long lastId = 0;
            int written = 0;
            while (written < task.total) {
                int limit = Math.min(STREAM_BATCH, task.total - written);
                List<Map<String, Object>> rows = jdbc.query(
                        "SELECT id, user_id, action, amount, created_at FROM log_record"
                                + " WHERE id > ? ORDER BY id LIMIT ?",
                        (rs, i) -> rowOf(rs), lastId, limit);
                if (rows.isEmpty()) {
                    break;
                }
                for (Map<String, Object> row : rows) {
                    writeRow(writer, row);
                    lastId = ((Number) row.get("id")).longValue();
                    written++;
                }
                task.processed = written;              // 每批更新进度，页面据此画进度条
                task.peakMb = Math.max(task.peakMb, estimatedRowMb(rows.size()));
            }
            // #/anchor:export2
        }
    }

    private double estimatedRowMb(int rows) {
        return Math.round(rows * 220 / 1024.0 / 1024.0 * 10) / 10.0;
    }

    public List<Map<String, Object>> list() {
        List<Map<String, Object>> out = new ArrayList<>();
        tasks.values().stream()
                .sorted((a, b) -> b.createdAt.compareTo(a.createdAt))
                .limit(10)
                .forEach(t -> out.add(snapshot(t)));
        return out;
    }

    public Map<String, Object> status(String id) {
        ExportTask task = tasks.get(id);
        if (task == null) {
            throw new BizException(404, "EXPORT_NOT_FOUND", "导出任务不存在：" + id);
        }
        return snapshot(task);
    }

    public Resource download(String id) {
        ExportTask task = tasks.get(id);
        if (task == null) {
            throw new BizException(404, "EXPORT_NOT_FOUND", "导出任务不存在：" + id);
        }
        if (!"DONE".equals(task.status)) {
            throw new BizException(409, "EXPORT_NOT_READY", "导出尚未完成，当前状态：" + task.status);
        }
        if (!Files.isReadable(task.file)) {
            throw new BizException(410, "EXPORT_FILE_LOST", "导出文件已不存在，请重新导出");
        }
        return new FileSystemResource(task.file);
    }

    /** 重置时清掉任务与临时文件，避免课堂演示残留上一轮的进度 */
    public synchronized int reset() {
        if (tasks.values().stream().anyMatch(t -> "QUEUED".equals(t.status) || "RUNNING".equals(t.status))) {
            throw new BizException(409, "EXPORTS_IN_PROGRESS", "有导出任务正在排队或执行，完成后再重置");
        }
        for (ExportTask t : tasks.values()) {
            if (t.file != null) {
                try {
                    Files.deleteIfExists(t.file);
                } catch (IOException e) {
                    throw new BizException(500, "EXPORT_CLEANUP_FAILED", "导出文件正在使用或无法删除，请稍后重试");
                }
            }
        }
        tasks.clear();
        return queries.reseed();
    }

    private Map<String, Object> snapshot(ExportTask task) {
        String status = task.status;
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", task.id);
        body.put("mode", task.mode);
        body.put("status", status);
        body.put("active", "QUEUED".equals(status) || "RUNNING".equals(status));
        body.put("total", task.total);
        body.put("processed", task.processed);
        body.put("percent", task.total == 0 ? 0 : Math.round(100.0 * task.processed / task.total));
        body.put("elapsedMs", task.elapsedMs);
        body.put("peakMb", task.peakMb);
        body.put("error", task.error);
        body.put("downloadUrl", "DONE".equals(status) ? "/api/export/" + task.id + "/download" : null);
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

    private void writeRow(BufferedWriter writer, Map<String, Object> row) throws IOException {
        writer.write(row.get("id") + "," + row.get("userId") + "," + row.get("action") + ","
                + row.get("amount") + "," + row.get("createdAt"));
        writer.newLine();
    }
}
