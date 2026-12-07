package com.example.idem.service;

import com.example.idem.support.BizException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 幂等的三个落点：下单接口、支付回调、MQ 消费。
 * 手法完全一样——先让唯一索引「抢坑」，抢到才执行业务，抢不到就返回已有结果。
 */
@Service
public class IdempotencyService {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** 种子数据统一打 SEED 标记：T+1 对账只核对种子账单，不把课堂新建的演示单算成差异 */
    private static final List<Object[]> SEED_ORDERS = List.of(
            new Object[]{"ORD-1001", 100, "PAID", "SEED-1001", "SEED"},
            new Object[]{"ORD-1002", 200, "PAID", "SEED-1002", "SEED"},
            new Object[]{"ORD-1003", 300, "PAID", "SEED-1003", "SEED"},
            new Object[]{"ORD-1006", 600, "CREATED", "SEED-1006", "SEED"});

    /** 渠道账单：与本地账本故意造出 4 类差异（金额、本地多单、渠道多单、状态） */
    private static final List<Object[]> SEED_BILLS = List.of(
            new Object[]{"ORD-1001", 100, "PAID", "2026-12-06"},
            new Object[]{"ORD-1002", 199, "PAID", "2026-12-06"},
            new Object[]{"ORD-1004", 400, "PAID", "2026-12-06"},
            new Object[]{"ORD-1006", 600, "PAID", "2026-12-06"});

    private final JdbcTemplate jdbc;
    private final EventLogService eventLog;

    public IdempotencyService(JdbcTemplate jdbc, EventLogService eventLog) {
        this.jdbc = jdbc;
        this.eventLog = eventLog;
    }

    @Transactional
    // #anchor:order
    /** 下单接口幂等：唯一索引先抢坑，抢不到就是重复请求，返回首次结果而不是报错 */
    public Map<String, Object> createOrder(String orderNo, int amount, String idemKey) {
        try {
            jdbc.update("INSERT INTO biz_order (order_no, amount, status, idem_key, source, created_at)"
                    + " VALUES (?, ?, 'CREATED', ?, 'DEMO', ?)", orderNo, amount, idemKey, LocalDateTime.now());
        } catch (DuplicateKeyException e) {
            // 并发下也只有一个事务能插入成功：唯一索引就是数据库层的幂等闸门
            Map<String, Object> existed = matchingOrder(idemKey, orderNo, amount);
            eventLog.record("ORDER", "DUPLICATE", "幂等键 " + idemKey + " 重复提交，未重复下单");
            return createdResult(false, existed);
        }
        eventLog.record("ORDER", "APPLIED", "下单成功 " + orderNo + "，幂等键 " + idemKey);
        return createdResult(true, findByIdemKey(idemKey));
    }
    // #/anchor:order

    // #anchor:pay
    /** 支付回调幂等：渠道会把同一条回调重推多次，靠回调去重表只记账一次 */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Map<String, Object> payCallback(String orderNo, String idemKey) {
        Map<String, Object> order = findByOrderNo(orderNo);
        if (order == null) {
            throw new BizException(404, "ORDER_NOT_FOUND", "订单不存在：" + orderNo);
        }
        try {
            jdbc.update("INSERT INTO pay_callback (order_no, idem_key, created_at) VALUES (?, ?, ?)",
                    orderNo, idemKey, LocalDateTime.now());
        } catch (DuplicateKeyException e) {
            // 重复回调不是错误：幂等的结果就是「再回一次也一样成功」
            eventLog.record("PAY", "DUPLICATE", "回调幂等键 " + idemKey + " 重复，直接返回成功");
            return callbackResult(true, matchingCallback(idemKey, orderNo));
        }
        int rows = jdbc.update("UPDATE biz_order SET status = 'PAID' WHERE order_no = ? AND status = 'CREATED'", orderNo);
        eventLog.record("PAY", rows == 1 ? "APPLIED" : "NOOP",
                rows == 1 ? "回调记账成功 " + orderNo : orderNo + " 已是终态，回调不再改状态");
        return callbackResult(false, findByOrderNo(orderNo));
    }
    // #/anchor:pay

    // #anchor:mq
    /** MQ 消费幂等：消息「至少一次」投递必然重投，消费方按 msg_id 去重，业务只生效一次 */
    private Map<String, Object> redeliver(String msgId, int times) {
        int applied = 0;
        int duplicated = 0;
        for (int i = 1; i <= times; i++) {
            try {
                jdbc.update("INSERT INTO consume_log (msg_id, recv_count, apply_count, last_at)"
                        + " VALUES (?, 1, 1, ?)", msgId, LocalDateTime.now());
                applied++;
            } catch (DuplicateKeyException e) {
                // 重投：只累加「收到次数」，绝不再执行业务（apply_count 永远是 1）
                jdbc.update("UPDATE consume_log SET recv_count = recv_count + 1, last_at = ? WHERE msg_id = ?",
                        LocalDateTime.now(), msgId);
                duplicated++;
            }
        }
        Map<String, Object> stat = messageStat(msgId);
        eventLog.record("MQ", duplicated > 0 ? "DUPLICATE" : "APPLIED",
                msgId + " 投递 " + times + " 次：执行业务 " + applied + " 次，去重拦截 " + duplicated + " 次");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("msgId", msgId);
        body.put("received", times);
        body.put("applied", applied);
        body.put("duplicated", duplicated);
        body.put("applyCount", stat.get("applyCount"));
        body.put("recvCount", stat.get("recvCount"));
        return body;
    }
    // #/anchor:mq

    public Map<String, Object> simulateRedelivery(String msgId, int times, int failuresBeforeSuccess) {
        Map<String, Object> previous = messageStat(msgId);
        boolean alreadyApplied = ((Number) previous.get("applyCount")).intValue() > 0;
        int failed = alreadyApplied ? 0 : failuresBeforeSuccess;
        boolean deadLettered = recordFailedAttempts(msgId, times, failed);
        Map<String, Object> body = deadLettered ? new LinkedHashMap<>(previous) : redeliver(msgId, times - failed);
        body.put("msgId", msgId);
        body.put("received", times);
        body.put("failed", failed);
        body.put("retried", deadLettered ? failed - 1 : failed);
        body.put("deadLettered", deadLettered);
        body.putIfAbsent("applied", 0);
        body.putIfAbsent("duplicated", 0);
        return body;
    }

    // #anchor:retry
    private boolean recordFailedAttempts(String msgId, int times, int failed) {
        for (int attempt = 1; attempt <= failed; attempt++) {
            if (attempt == times) {
                eventLog.record("MQ", "DEAD_LETTER", msgId + " 第 " + attempt + " 次仍失败 → 模拟入死信");
                return true;
            }
            eventLog.record("MQ", "RETRY", msgId + " 第 " + attempt + " 次处理失败 → 等待重试");
        }
        return false;
    }
    // #/anchor:retry

    public List<Map<String, Object>> orders() {
        return jdbc.query("SELECT id, order_no, amount, status, idem_key, source, created_at FROM biz_order ORDER BY id",
                (rs, i) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getLong("id"));
                    row.put("orderNo", rs.getString("order_no"));
                    row.put("amount", rs.getInt("amount"));
                    String status = rs.getString("status");
                    row.put("status", status);
                    // 是否还能接收支付回调由后端判断，前端不再硬编码状态枚举
                    row.put("payable", "CREATED".equals(status));
                    row.put("idemKey", rs.getString("idem_key"));
                    row.put("source", rs.getString("source"));
                    row.put("createdAt", rs.getTimestamp("created_at").toLocalDateTime().format(TIME));
                    return row;
                });
    }

    public List<Map<String, Object>> messages() {
        return jdbc.query("SELECT msg_id, recv_count, apply_count, last_at FROM consume_log ORDER BY id DESC",
                (rs, i) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("msgId", rs.getString("msg_id"));
                    row.put("recvCount", rs.getInt("recv_count"));
                    row.put("applyCount", rs.getInt("apply_count"));
                    row.put("lastAt", rs.getTimestamp("last_at").toLocalDateTime().format(TIME));
                    return row;
                });
    }

    /** 真实重置：清空全部演示表并重建种子账单（POST /api/reset 与启动初始化共用） */
    @Transactional
    public Map<String, Object> reset() {
        jdbc.update("DELETE FROM event_log");
        jdbc.update("DELETE FROM recon_handle");
        jdbc.update("DELETE FROM channel_bill");
        jdbc.update("DELETE FROM async_task");
        jdbc.update("DELETE FROM consume_log");
        jdbc.update("DELETE FROM pay_callback");
        jdbc.update("DELETE FROM biz_order");
        for (Object[] o : SEED_ORDERS) {
            jdbc.update("INSERT INTO biz_order (order_no, amount, status, idem_key, source, created_at)"
                    + " VALUES (?, ?, ?, ?, ?, ?)", o[0], o[1], o[2], o[3], o[4], LocalDateTime.now());
        }
        for (Object[] b : SEED_BILLS) {
            jdbc.update("INSERT INTO channel_bill (order_no, amount, status, bill_date) VALUES (?, ?, ?, ?)", b);
        }
        eventLog.record("RESET", "OK", "演示数据重置：4 张本地单 / 4 条渠道账单 / 0 条消息 / 0 个任务");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orders", count("biz_order"));
        body.put("bills", count("channel_bill"));
        return body;
    }

    public Map<String, Object> overview() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("orders", count("biz_order"));
        body.put("messages", count("consume_log"));
        body.put("tasks", count("async_task"));
        body.put("bills", count("channel_bill"));
        body.put("handled", count("recon_handle"));
        return body;
    }

    private int count(String table) {
        Integer n = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return n == null ? 0 : n;
    }

    private Map<String, Object> findByIdemKey(String idemKey) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT id, order_no, amount, status, idem_key FROM biz_order WHERE idem_key = ?", idemKey);
        return rows.isEmpty() ? null : camel(rows.get(0));
    }

    private Map<String, Object> matchingOrder(String idemKey, String orderNo, int amount) {
        Map<String, Object> order = findByIdemKey(idemKey);
        if (order == null || !orderNo.equals(order.get("orderNo"))
                || amount != ((Number) order.get("amount")).intValue()) {
            throw new BizException(409, "IDEM_CONFLICT", "订单号已存在，或幂等键已用于不同的订单/金额");
        }
        return order;
    }

    private Map<String, Object> matchingCallback(String idemKey, String orderNo) {
        List<String> orders = jdbc.queryForList(
                "SELECT order_no FROM pay_callback WHERE idem_key = ?", String.class, idemKey);
        if (orders.isEmpty() || !orderNo.equals(orders.getFirst())) {
            throw new BizException(409, "IDEM_CONFLICT", "回调幂等键已用于其他订单");
        }
        return findByOrderNo(orderNo);
    }

    private Map<String, Object> findByOrderNo(String orderNo) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT id, order_no, amount, status, idem_key FROM biz_order WHERE order_no = ? ORDER BY id DESC", orderNo);
        return rows.isEmpty() ? null : camel(rows.get(0));
    }

    private Map<String, Object> messageStat(String msgId) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT recv_count, apply_count FROM consume_log WHERE msg_id = ?", msgId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("recvCount", rows.isEmpty() ? 0 : rows.get(0).get("recv_count"));
        body.put("applyCount", rows.isEmpty() ? 0 : rows.get(0).get("apply_count"));
        return body;
    }

    /** 下划线列名 → 页面用的驼峰键，避免把数据库命名漏给前端 */
    private Map<String, Object> camel(Map<String, Object> row) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", row.get("id"));
        out.put("orderNo", row.get("order_no"));
        out.put("amount", row.get("amount"));
        out.put("status", row.get("status"));
        out.put("idemKey", row.get("idem_key"));
        return out;
    }

    private Map<String, Object> createdResult(boolean created, Map<String, Object> order) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("created", created);
        body.put("order", order);
        return body;
    }

    private Map<String, Object> callbackResult(boolean duplicate, Map<String, Object> order) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("duplicate", duplicate);
        body.put("order", order);
        return body;
    }

    /** 便于 Controller 统一做「缺参 / 空串 → 400」校验 */
    public static void requireText(String value, String field, String code) {
        if (value == null || value.isBlank()) {
            throw new BizException(400, code, "缺少必填参数：" + field);
        }
    }

    public static void requireRange(int value, int min, int max, String field, String code) {
        if (value < min || value > max) {
            throw new BizException(400, code, field + " 必须在 " + min + " ~ " + max + " 之间");
        }
    }
}
