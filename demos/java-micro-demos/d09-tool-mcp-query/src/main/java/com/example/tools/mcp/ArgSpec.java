package com.example.tools.mcp;

/**
 * 一个工具入参的「合同」：名字、类型、是否必填、格式正则。
 * 它会被翻译成 JSON Schema 发给模型，也会在执行前拿来校验模型给的参数——同一份定义，两处使用。
 */
public record ArgSpec(String name, String type, boolean required, String pattern, String description) {
}
