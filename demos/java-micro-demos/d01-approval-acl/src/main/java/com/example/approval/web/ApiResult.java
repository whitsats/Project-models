package com.example.approval.web;

/** 统一响应壳：code=0 表示成功，bizCode 区分同一 HTTP 状态下的具体业务原因（如 ROLE_DENIED / SCOPE_DENIED） */
public record ApiResult<T>(int code, String bizCode, String message, T data, String traceId) {

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(0, "OK", "ok", data, TraceIdHolder.current());
    }

    public static <T> ApiResult<T> fail(int code, String bizCode, String message) {
        return new ApiResult<>(code, bizCode, message, null, TraceIdHolder.current());
    }
}
