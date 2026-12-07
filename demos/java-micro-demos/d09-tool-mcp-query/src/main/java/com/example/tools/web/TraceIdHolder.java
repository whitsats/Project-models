package com.example.tools.web;

import org.slf4j.MDC;

/** 链路号存取：同一个 traceId 同时出现在日志、响应头和响应体里。 */
public final class TraceIdHolder {

    public static final String KEY = "traceId";

    private TraceIdHolder() {
    }

    public static String current() {
        String value = MDC.get(KEY);
        return value == null ? "-" : value;
    }
}
