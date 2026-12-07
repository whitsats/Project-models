package com.example.approval.web;

import org.slf4j.MDC;

/**
 * 当前请求的链路号。Filter 写进 MDC，日志格式里的 %X{traceId} 会自动带上，
 * 错误响应也能顺手拿到同一个号——这就是「前端报错截图 → 后端日志」能对上的原因。
 */
public final class TraceIdHolder {

    public static final String KEY = "traceId";

    public static String current() {
        return MDC.get(KEY);
    }

    private TraceIdHolder() {
    }
}
