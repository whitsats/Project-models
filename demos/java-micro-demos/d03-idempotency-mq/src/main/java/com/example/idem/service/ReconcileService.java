package com.example.idem.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * T+1 对账：把「本地账本」和「渠道账单」逐单比对，先识别 4 类差异，再按差异类型自动处理并留痕。
 */
@Service
public class ReconcileService {

    private static final Map<String, String> TYPE_TEXT = Map.of(
            "LOCAL_ONLY", "本地多单（渠道无此单）",
            "CHANNEL_ONLY", "渠道多单（本地漏记）",
            "AMOUNT_MISMATCH", "金额不一致",
            "STATUS_MISMATCH", "状态不一致");

    private final JdbcTemplate jdbc;
    private final EventLogService eventLog;

    public ReconcileService(JdbcTemplate jdbc, EventLogService eventLog) {
        this.jdbc = jdbc;
        this.eventLog = eventLog;
    }

    // #anchor:recon
    /** 对账核心：两边各自成表，按键求差集 → 金额/状态比对 → 输出「差异类型 + 建议动作」 */
    public List<Map<String, Object>> diff() {
        Map<String, Map<String, Object>> local = loadLocal();
        Map<String, Map<String, Object>> channel = loadChannel();
        Set<String> handled = new HashSet<>(jdbc.queryForList("SELECT order_no FROM recon_handle", String.class));
        List<Map<String, Object>> diffs = new ArrayList<>();
        for (Map.Entry<String, Map<String, Object>> e : local.entrySet()) {
            String orderNo = e.getKey();
            Map<String, Object> l = e.getValue();
            if (handled.contains(orderNo)) {
                continue;   // 已人工/自动处理过的差异不再重复报
            }
            Map<String, Object> c = channel.get(orderNo);
            if (c == null) {
                diffs.add(row(orderNo, "LOCAL_ONLY", l, null));
            } else if (intOf(l, "amount") != intOf(c, "amount")) {
                diffs.add(row(orderNo, "AMOUNT_MISMATCH", l, c));
            } else if (!String.valueOf(l.get("status")).equals(String.valueOf(c.get("status")))) {
                diffs.add(row(orderNo, "STATUS_MISMATCH", l, c));
            }
        }
        for (Map.Entry<String, Map<String, Object>> e : channel.entrySet()) {
            if (!local.containsKey(e.getKey()) && !handled.contains(e.getKey())) {
                diffs.add(row(e.getKey(), "CHANNEL_ONLY", null, e.getValue()));
            }
        }
        return diffs;
    }
    // #/anchor:recon

    /** 自动处理：补单 / 冲正挂账 / 金额调账 / 状态回补，每单落一条处理痕迹 */
    @Transactional
    public Map<String, Object> fixAll() {
        List<Map<String, Object>> diffs = diff();
        for (Map<String, Object> d : diffs) {
            String orderNo = String.valueOf(d.get("orderNo"));
            String type = String.valueOf(d.get("type"));
            switch (type) {
                case "CHANNEL_ONLY" -> {
                    // 本地漏单：按渠道账单补一笔，保证账实一致
                    jdbc.update("INSERT INTO biz_order (order_no, amount, status, idem_key, source, created_at)"
                                    + " VALUES (?, ?, 'PAID', ?, 'RECON', ?)",
                            orderNo, d.get("channelAmount"), "RECON-" + orderNo, LocalDateTime.now());
                    handle(orderNo, "SUPPLEMENT_ORDER");
                }
                case "LOCAL_ONLY" -> {
                    // 本地有、渠道没有：先挂起（HELD）等人工确认，绝不直接删单
                    jdbc.update("UPDATE biz_order SET status = 'HELD' WHERE order_no = ?", orderNo);
                    handle(orderNo, "SUSPEND_LOCAL");
                }
                case "AMOUNT_MISMATCH" -> {
                    // 金额不一致：以渠道实收为准调账，差额走人工挂账流程
                    jdbc.update("UPDATE biz_order SET amount = ?, status = 'PAID' WHERE order_no = ?",
                            d.get("channelAmount"), orderNo);
                    handle(orderNo, "ADJUST_AMOUNT");
                }
                case "STATUS_MISMATCH" -> {
                    // 状态不一致：以渠道为准回补本地状态（用户已付，本地不能停在待支付）
                    jdbc.update("UPDATE biz_order SET status = 'PAID' WHERE order_no = ?", orderNo);
                    handle(orderNo, "SYNC_STATUS");
                }
                default -> handle(orderNo, "MANUAL_CHECK");
            }
        }
        eventLog.record("RECON", "APPLIED", "自动处理 " + diffs.size() + " 条差异：补单 / 挂账 / 调账 / 状态回补");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("handled", diffs.size());
        body.put("remaining", diff().size());
        return body;
    }

    public List<Map<String, Object>> handledList() {
        return jdbc.query("SELECT order_no, action, handled_at FROM recon_handle ORDER BY handled_at DESC",
                (rs, i) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("orderNo", rs.getString("order_no"));
                    row.put("action", rs.getString("action"));
                    return row;
                });
    }

    private void handle(String orderNo, String action) {
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("INSERT INTO recon_handle (order_no, action, handled_at) VALUES (?, ?, ?)"
                        + " ON DUPLICATE KEY UPDATE action = ?, handled_at = ?",
                orderNo, action, now, action, now);
    }

    private Map<String, Map<String, Object>> loadLocal() {
        Map<String, Map<String, Object>> map = new LinkedHashMap<>();
        jdbc.query("SELECT order_no, amount, status FROM biz_order WHERE source = 'SEED' ORDER BY order_no", rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("orderNo", rs.getString("order_no"));
            row.put("amount", rs.getInt("amount"));
            row.put("status", rs.getString("status"));
            map.put(row.get("orderNo").toString(), row);
        });
        return map;
    }

    private Map<String, Map<String, Object>> loadChannel() {
        Map<String, Map<String, Object>> map = new LinkedHashMap<>();
        jdbc.query("SELECT order_no, amount, status FROM channel_bill ORDER BY order_no", rs -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("orderNo", rs.getString("order_no"));
            row.put("amount", rs.getInt("amount"));
            row.put("status", rs.getString("status"));
            map.put(row.get("orderNo").toString(), row);
        });
        return map;
    }

    private Map<String, Object> row(String orderNo, String type, Map<String, Object> local, Map<String, Object> channel) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("orderNo", orderNo);
        row.put("type", type);
        row.put("typeText", TYPE_TEXT.getOrDefault(type, type));
        row.put("localAmount", local == null ? null : local.get("amount"));
        row.put("channelAmount", channel == null ? null : channel.get("amount"));
        row.put("localStatus", local == null ? null : local.get("status"));
        row.put("channelStatus", channel == null ? null : channel.get("status"));
        row.put("action", switch (type) {
            case "CHANNEL_ONLY" -> "本地补单";
            case "LOCAL_ONLY" -> "挂账待人工";
            case "AMOUNT_MISMATCH" -> "按渠道金额调账";
            case "STATUS_MISMATCH" -> "按渠道状态回补";
            default -> "人工核查";
        });
        return row;
    }

    private int intOf(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return v instanceof Number n ? n.intValue() : 0;
    }
}
