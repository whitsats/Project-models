package com.example.tools.web;

/**
 * 统一响应壳：code=0 表示成功，bizCode 区分同一 HTTP 状态下的具体业务原因。
 * 工具被拦截不是「服务器故障」：拦截用 4xx + bizCode，data 里仍带回执行轨迹，页面可以完整讲解。
 */
public record ApiResult<T>(int code, String bizCode, String message, T data, String traceId) {

    public static <T> ApiResult<T> ok(T data) {
        return new ApiResult<>(0, "OK", "ok", data, TraceIdHolder.current());
    }

    public static <T> ApiResult<T> fail(int code, String bizCode, String message) {
        return new ApiResult<>(code, bizCode, message, null, TraceIdHolder.current());
    }

    /** 拦截类失败：HTTP 4xx，但把轨迹一并回传，前端照着轨迹讲清「被哪一道闸门挡下」。 */
    public static <T> ApiResult<T> failWithData(int code, String bizCode, String message, T data) {
        return new ApiResult<>(code, bizCode, message, data, TraceIdHolder.current());
    }
}
