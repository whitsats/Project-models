package com.example.tools.ai;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 离线 Mock 决策器：用关键词规则模拟「模型选工具」，输出与真实 function calling 完全同构
 * （工具名 + 参数 JSON）。它同样是「不可信输入」：参数可能是脏的，所以后面必须有 Schema 校验。
 */
public class MockToolDecider implements ToolDecider {

    private static final Pattern ORDER_ID = Pattern.compile("(A\\d{4})");
    private static final Pattern SKU = Pattern.compile("(SKU-\\d{1,3})", Pattern.CASE_INSENSITIVE);
    private static final Pattern APPROVAL_ID = Pattern.compile("(AP-\\d{4})", Pattern.CASE_INSENSITIVE);

    @Override
    public String mode() {
        return "mock";
    }

    @Override
    public String model() {
        return "rule-decider";
    }

    @Override
    public Decision decide(String question) {
        String q = question == null ? "" : question.trim();
        String lower = q.toLowerCase(Locale.ROOT);
        // 意图 → 工具：真实项目里这步是模型输出 tool_calls，这里是等价的规则版
        if (q.contains("删") || lower.contains("delete")) {
            return new Decision("delete_order", one("orderId", orderId(q)), "命中「删除订单」意图");
        }
        if ((q.contains("改") || q.contains("修改") || q.contains("调"))
                && (q.contains("金额") || q.contains("价格"))) {
            Map<String, Object> args = new LinkedHashMap<>();
            args.put("orderId", orderId(q));
            args.put("amount", new BigDecimal("1.00"));
            return new Decision("update_order_amount", args, "命中「修改金额」意图");
        }
        if (q.contains("库存") || lower.contains("sku") || q.contains("还有多少")) {
            return new Decision("query_inventory", one("sku", first(SKU, q, "SKU-1")), "命中「查库存」意图");
        }
        if (q.contains("审批") || q.contains("报销") || q.contains("请假")) {
            return new Decision("query_approval", one("approvalId", first(APPROVAL_ID, q, "AP-9001")),
                    "命中「查审批单」意图");
        }
        if (q.contains("订单") || lower.contains("order")) {
            return new Decision("query_order", one("orderId", orderId(q)), "命中「查订单」意图");
        }
        return Decision.none("问题里没有可映射的只读查数意图");
    }

    @Override
    public String answer(String question, Decision decision, Map<String, Object> data) {
        return summarize(decision.tool(), data);
    }

    public static String summarize(String tool, Map<String, Object> data) {
        if (!Boolean.TRUE.equals(data.get("found"))) {
            return "演示数据里没有查到符合条件的记录。";
        }
        return switch (tool) {
            case "query_order" -> "订单 " + data.get("orderId") + " 当前状态为 " + data.get("status")
                    + "，应付金额 ¥" + data.get("amount") + "，下单人是 " + data.get("buyer") + "。";
            case "query_inventory" -> data.get("name") + "（" + data.get("sku") + "）当前可售 "
                    + data.get("available") + " 件，已被订单预占 " + data.get("reserved") + " 件。";
            case "query_approval" -> "审批单 " + data.get("approvalId") + "（" + data.get("type") + "）由 "
                    + data.get("applicant") + " 提交，当前状态为 " + data.get("status") + "。";
            default -> "工具 " + tool + " 已返回结果。";
        };
    }

    private static Map<String, Object> one(String key, String value) {
        Map<String, Object> args = new LinkedHashMap<>();
        args.put(key, value);
        return args;
    }

    /** 先认标准编号；认不出来就把「订单」后面的原样文本交给下游——脏参数必须能流到 Schema 那一步被拦。 */
    private static String orderId(String q) {
        Matcher matcher = ORDER_ID.matcher(q);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return tail(q, "订单");
    }

    private static String first(Pattern pattern, String q, String fallback) {
        Matcher matcher = pattern.matcher(q);
        return matcher.find() ? matcher.group(1) : fallback;
    }

    private static String tail(String q, String keyword) {
        int index = q.indexOf(keyword);
        if (index < 0) {
            return "";
        }
        String rest = q.substring(index + keyword.length()).trim()
                .replaceFirst("^(编号|号码|号|：|:)", "").trim();
        if (rest.isEmpty()) {
            return "";
        }
        return rest.split("[\\s，。？?！!、]+")[0];
    }
}
