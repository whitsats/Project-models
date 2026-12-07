package com.example.paging.web;

import org.slf4j.MDC;

/** TraceId 的唯一存取口 */
public final class TraceIdHolder {

    public static final String KEY = "traceId";

    private TraceIdHolder() {
    }

    public static String current() {
        return MDC.get(KEY);
    }
}
