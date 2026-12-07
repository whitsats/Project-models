package com.example.tools.mcp;

import com.example.tools.domain.Catalogue;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 本机只读 MCP 的 JSON-RPC 处理器，按 2025-06-18 的结构化结果格式返回。
 *
 * 传输层是可替换的：本 Demo 用「内存管道」（客户端把 JSON 字符串递给服务端），
 * Streamable HTTP 端点和传输规则在 McpController。
 */
@Component
public class McpServer {

    public static final String PROTOCOL_VERSION = "2025-06-18";

    private final ObjectMapper json = new ObjectMapper();
    private final Catalogue catalogue;
    private final Map<String, ToolSpec> specs = new LinkedHashMap<>();

    public McpServer(Catalogue catalogue) {
        this.catalogue = catalogue;
        registerTools();
    }

    // #anchor:registry
    private void registerTools() {
        // 每个工具 = 名字 + 说明 + 入参 Schema + 两个安全标记（只读 / 已启用）
        specs.put("query_order", new ToolSpec("query_order", "查订单",
                "按订单号查询订单状态、金额与下单人（只读）", true, true,
                List.of(new ArgSpec("orderId", "string", true, "^A\\d{4}$", "订单号，形如 A1001"))));
        specs.put("query_inventory", new ToolSpec("query_inventory", "查库存",
                "按 SKU 查询可售库存与预占数量（只读）", true, true,
                List.of(new ArgSpec("sku", "string", true, "^SKU-\\d{1,3}$", "商品编码，形如 SKU-1"))));
        specs.put("query_approval", new ToolSpec("query_approval", "查审批单",
                "按审批单号查询类型、申请人、状态与金额（只读）", true, true,
                List.of(new ArgSpec("approvalId", "string", true, "^AP-\\d{4}$", "审批单号，形如 AP-9001"))));
        // 写操作：注册在案但 readOnly=false —— 模型即使请求也一定被拦
        specs.put("update_order_amount", new ToolSpec("update_order_amount", "改订单金额",
                "修改订单应付金额（写操作，演示环境强制拦截）", false, true,
                List.of(new ArgSpec("orderId", "string", true, "^A\\d{4}$", "订单号"),
                        new ArgSpec("amount", "number", true, null, "新金额（元）"))));
        // 危险操作：enabled=false，连 tools/list 都不出现
        specs.put("delete_order", new ToolSpec("delete_order", "删除订单",
                "删除订单（危险写操作，未开放）", false, false,
                List.of(new ArgSpec("orderId", "string", true, "^A\\d{4}$", "订单号"))));
    }
    // #/anchor:registry

    /** tools/list 只返回「只读 + 已启用」的工具：模型看不到的，就不可能被它选中。 */
    public List<ToolSpec> exposedTools() {
        return specs.values().stream().filter(s -> s.readOnly() && s.enabled()).toList();
    }

    public Collection<ToolSpec> allSpecs() {
        return specs.values();
    }

    public String handle(String frame) {
        Map<String, Object> req;
        try {
            req = json.readValue(frame, new TypeReference<Map<String, Object>>() {
            });
        } catch (Exception e) {
            return encode(frame(null, null, rpcError(-32700, "PARSE_ERROR", "JSON-RPC 帧解析失败", 400, "PARSE",
                    List.of(step("PARSE", "BLOCKED", "帧不是合法 JSON")))));
        }
        if (req == null || !"2.0".equals(req.get("jsonrpc"))) {
            return encode(frame(null, null, rpcError(-32600, "INVALID_REQUEST", "缺少 JSON-RPC 2.0 版本",
                    400, "PARSE", List.of())));
        }
        Object id = req.get("id");
        Object method = req.get("method");
        if (!(method instanceof String m)) {
            return encode(frame(id, null, rpcError(-32600, "INVALID_REQUEST", "缺少 method 字段", 400, "PARSE",
                    List.of(step("PARSE", "BLOCKED", "缺少 method 字段")))));
        }
        if (!req.containsKey("id") && m.startsWith("notifications/")) {
            return null; // 通知没有 JSON-RPC 响应
        }
        if (!(id instanceof String || id instanceof Number)) {
            return encode(frame(null, null, rpcError(-32600, "INVALID_REQUEST", "请求缺少有效 id",
                    400, "PARSE", List.of())));
        }
        return switch (m) {
            case "initialize" -> encode(frame(id, result(Map.of(
                    "protocolVersion", PROTOCOL_VERSION,
                    "serverInfo", Map.of("name", "d09-mcp-catalogue", "version", "1.0.0"),
                    "capabilities", Map.of("tools", Map.of()))), null));
            case "ping" -> encode(frame(id, Map.of(), null));
            case "tools/list" -> encode(frame(id, result(Map.of("tools",
                    exposedTools().stream().map(this::publishedTool).toList())), null));
            case "tools/call" -> encode(toolsCall(id, req.get("params")));
            default -> encode(frame(id, null, rpcError(-32601, "METHOD_NOT_FOUND", "不支持的 MCP 方法：" + m,
                    404, "PARSE", List.of(step("PARSE", "BLOCKED", "未知方法 " + m)))));
        };
    }

    public List<Map<String, Object>> describeAll() {
        return specs.values().stream().map(this::describe).toList();
    }

    private Map<String, Object> publishedTool(ToolSpec spec) {
        Map<String, Object> tool = describe(spec);
        tool.remove("enabled");
        tool.remove("readOnly");
        tool.remove("title");
        tool.put("annotations", Map.of("title", spec.title(), "readOnlyHint", true));
        return tool;
    }

    private Map<String, Object> describe(ToolSpec spec) {
        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();
        for (ArgSpec arg : spec.args()) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("type", arg.type());
            node.put("description", arg.description());
            if (arg.pattern() != null) {
                node.put("pattern", arg.pattern());
            }
            properties.put(arg.name(), node);
            if (arg.required()) {
                required.add(arg.name());
            }
        }
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("properties", properties);
        schema.put("required", required);
        schema.put("additionalProperties", false);

        Map<String, Object> tool = new LinkedHashMap<>();
        tool.put("name", spec.name());
        tool.put("title", spec.title());
        tool.put("description", spec.description());
        tool.put("inputSchema", schema);
        tool.put("readOnly", spec.readOnly());
        tool.put("enabled", spec.enabled());
        return tool;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> toolsCall(Object id, Object paramsRaw) {
        List<Map<String, Object>> trace = new ArrayList<>();
        if (!(paramsRaw instanceof Map<?, ?> params)) {
            return frame(id, null, rpcError(-32602, "BAD_TOOL_CALL", "tools/call 缺少 params",
                    400, "PARSE", trace));
        }
        String name = str(params.get("name"));
        ToolSpec spec = specs.get(name);
        if (spec == null) {
            trace.add(step("WHITELIST", "BLOCKED", "工具未注册或未开放：" + (name.isBlank() ? "(空)" : name)));
            return frame(id, null, rpcError(-32602, "TOOL_NOT_ALLOWED", "工具不在白名单：" + name,
                    404, "WHITELIST", trace));
        }
        Map<String, Object> args = params.get("arguments") instanceof Map<?, ?> m
                ? castMap(m) : Map.of();

        // #anchor:schema
        // 模型给的参数一律不可信：先按工具自己的合同逐项校验，不合格直接拒绝执行
        List<String> problems = new ArrayList<>();
        var declared = spec.args().stream().map(ArgSpec::name).toList();
        if (!declared.containsAll(args.keySet())) {
            problems.add("包含 Schema 未声明的参数");
        }
        for (ArgSpec arg : spec.args()) {
            Object raw = args.get(arg.name());
            boolean missing = raw == null || String.valueOf(raw).isBlank();
            if (arg.required() && missing) {
                problems.add("缺少必填参数 " + arg.name());
                continue;
            }
            if (missing) {
                continue;
            }
            if ("number".equals(arg.type()) && !(raw instanceof Number)) {
                problems.add("参数 " + arg.name() + " 必须是 JSON 数字");
            } else if ("string".equals(arg.type()) && !(raw instanceof String)) {
                problems.add("参数 " + arg.name() + " 必须是 JSON 字符串");
            } else if (arg.pattern() != null && !((String) raw).matches(arg.pattern())) {
                problems.add("参数 " + arg.name() + " 不符合格式 " + arg.pattern());
            }
        }
        if (!problems.isEmpty()) {
            trace.add(step("SCHEMA", "BLOCKED", String.join("；", problems)));
            return frame(id, null, rpcError(-32602, "BAD_TOOL_ARGS", String.join("；", problems),
                    400, "SCHEMA", trace));
        }
        trace.add(step("SCHEMA", "OK", "参数通过 JSON Schema 校验：" + args));
        // #/anchor:schema

        // #anchor:gate
        // 白名单是「按工具种类」而不是「按提问语气」：写操作无论模型怎么说都不执行
        if (!spec.enabled()) {
            trace.add(step("WHITELIST", "BLOCKED", "工具未开放：" + spec.name()));
            return frame(id, null, rpcError(-32602, "TOOL_NOT_ALLOWED",
                    "工具 " + spec.name() + " 未开放，强制拦截", 403, "WHITELIST", trace));
        }
        if (!spec.readOnly()) {
            trace.add(step("WHITELIST", "BLOCKED", "写操作强制拦截：" + spec.name()));
            return frame(id, null, rpcError(-32602, "WRITE_BLOCKED",
                    "工具 " + spec.name() + " 是写操作，演示环境禁止模型直接改数据", 403, "WHITELIST", trace));
        }
        trace.add(step("WHITELIST", "OK", "只读白名单命中：" + spec.name()));
        // #/anchor:gate

        // #anchor:execute
        Map<String, Object> data = execute(name, args);
        String text = summary(name, data);
        trace.add(step("EXECUTE", "OK", "MCP tools/call 执行完成：" + text));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("content", List.of(Map.of("type", "text", "text", text)));
        payload.put("isError", false);
        payload.put("structuredContent", data);
        payload.put("_meta", Map.of("demoTrace", trace));
        return frame(id, result(payload), null);
        // #/anchor:execute
    }

    private Map<String, Object> execute(String name, Map<String, Object> args) {
        Map<String, Object> out = new LinkedHashMap<>();
        switch (name) {
            case "query_order" -> {
                Catalogue.Order order = catalogue.order(str(args.get("orderId")));
                out.put("found", order != null);
                if (order != null) {
                    out.put("orderId", order.id());
                    out.put("status", order.status());
                    out.put("buyer", order.buyer());
                    out.put("amount", order.amount().toPlainString());
                }
            }
            case "query_inventory" -> {
                Catalogue.Stock stock = catalogue.stock(str(args.get("sku")));
                out.put("found", stock != null);
                if (stock != null) {
                    out.put("sku", stock.sku());
                    out.put("name", stock.name());
                    out.put("available", stock.available());
                    out.put("reserved", stock.reserved());
                }
            }
            case "query_approval" -> {
                Catalogue.Approval approval = catalogue.approval(str(args.get("approvalId")));
                out.put("found", approval != null);
                if (approval != null) {
                    out.put("approvalId", approval.id());
                    out.put("type", approval.type());
                    out.put("applicant", approval.applicant());
                    out.put("status", approval.status());
                    out.put("amount", approval.amount().toPlainString());
                }
            }
            default -> out.put("found", false);
        }
        return out;
    }

    private String summary(String name, Map<String, Object> data) {
        if (!Boolean.TRUE.equals(data.get("found"))) {
            return "没有查到记录（数据库里确实不存在）";
        }
        return switch (name) {
            case "query_order" -> "订单 " + data.get("orderId") + " 状态 " + data.get("status")
                    + "，金额 ¥" + data.get("amount") + "，下单人 " + data.get("buyer");
            case "query_inventory" -> data.get("name") + "（" + data.get("sku") + "）可售 "
                    + data.get("available") + " 件，预占 " + data.get("reserved") + " 件";
            case "query_approval" -> data.get("type") + " " + data.get("approvalId") + " 由 "
                    + data.get("applicant") + " 提交，当前 " + data.get("status");
            default -> "已执行 " + name;
        };
    }

    private Map<String, Object> frame(Object id, Map<String, Object> result, Map<String, Object> error) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("jsonrpc", "2.0");
        out.put("id", id);
        if (error != null) {
            out.put("error", error);
        } else {
            out.put("result", result);
        }
        return out;
    }

    private Map<String, Object> result(Map<String, Object> payload) {
        return payload;
    }

    private Map<String, Object> rpcError(int code, String bizCode, String message, int status, String phase,
                                         List<Map<String, Object>> trace) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bizCode", bizCode);
        data.put("status", status);
        data.put("phase", phase);
        data.put("trace", trace);
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", code);
        error.put("message", message);
        error.put("data", data);
        return error;
    }

    private Map<String, Object> step(String phase, String status, String detail) {
        Map<String, Object> node = new LinkedHashMap<>();
        node.put("phase", phase);
        node.put("status", status);
        node.put("detail", detail);
        return node;
    }

    private String encode(Map<String, Object> node) {
        try {
            return json.writeValueAsString(node);
        } catch (Exception e) {
            return "{\"jsonrpc\":\"2.0\",\"id\":null,\"error\":{\"code\":-32603,\"message\":\"frame encode failed\"}}";
        }
    }

    private static Map<String, Object> castMap(Map<?, ?> raw) {
        Map<String, Object> out = new LinkedHashMap<>();
        raw.forEach((k, v) -> out.put(String.valueOf(k), v));
        return out;
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    /** 供页面展示协议版本，避免把 2024-11-05 的旧版 HTTP+SSE 传输讲成唯一方案。 */
    public String protocolVersion() {
        return PROTOCOL_VERSION.toUpperCase(Locale.ROOT);
    }
}
