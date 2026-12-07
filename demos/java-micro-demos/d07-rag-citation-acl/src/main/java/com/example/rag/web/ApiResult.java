package com.example.rag.web;

/**
 * 统一响应壳：code=0 表示成功，bizCode 区分同一 HTTP 状态下的具体业务原因。
 * 降级不是错误：code 仍为 0，但 bizCode 写成 AI_TIMEOUT_DEGRADED，前端据此显示黄色提示而不是红色报错。
 */
public record ApiResult<T>(int code, String bizCode, String message, T data, String traceId) {

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(0, "OK", "ok", data, TraceIdHolder.current());
    }

    public static <T> ApiResult<T> degraded(T data, String bizCode, String message) {
        return new ApiResult<>(0, bizCode, message, data, TraceIdHolder.current());
    }

    public static <T> ApiResult<T> fail(int code, String bizCode, String message) {
        return new ApiResult<>(code, bizCode, message, null, TraceIdHolder.current());
    }
}
