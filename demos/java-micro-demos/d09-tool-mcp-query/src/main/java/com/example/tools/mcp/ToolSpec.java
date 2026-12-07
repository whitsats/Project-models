package com.example.tools.mcp;

import java.util.List;

/**
 * 工具规格：readOnly 与 enabled 是两道闸门的物理依据。
 * - readOnly=true  → 允许模型调用（查数类）
 * - readOnly=false → 无论模型怎么请求都拒绝执行（改金额、删订单）
 * - enabled=false  → 连 tools/list 都不出现，模型根本看不到
 */
public record ToolSpec(String name, String title, String description, boolean readOnly, boolean enabled,
                       List<ArgSpec> args) {
}
