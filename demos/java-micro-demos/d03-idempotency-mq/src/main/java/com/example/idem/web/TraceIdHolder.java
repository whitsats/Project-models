package com.example.idem.web;

import org.slf4j.MDC;

/** TraceId 的唯一存取口：业务代码只认它，不直接碰 MDC */
public final class TraceIdHolder {

    public static final String KEY = "traceId";

    private TraceIdHolder() {
    }

    public static String current() {
        return MDC.get(KEY);
    }
}
