package com.example.rag.web;

import com.example.rag.support.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常出口：调用方问题（坏 JSON / 错参数 / 缺 Content-Type / 错误方法）返 4xx，绝不返 500。
 * 统一显式设置 application/json，避免 SSE 端点携带 Accept: text/event-stream 时因内容协商失败误返 500。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private ResponseEntity<ApiResult<Void>> json(int status, String bizCode, String message) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(ApiResult.fail(status, bizCode, message));
    }

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResult<Void>> onBiz(BizException e) {
        log.warn("[{}] 业务拦截 {} - {}", TraceIdHolder.current(), e.code(), e.getMessage());
        return json(e.status(), e.code(), e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResult<Void>> onUnreadable(HttpMessageNotReadableException e) {
        log.warn("[{}] 请求体解析失败：{}", TraceIdHolder.current(), e.getMostSpecificCause().getMessage());
        return json(400, "BAD_JSON", "请求体格式不正确（JSON 解析失败）");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResult<Void>> onMissingResource(NoResourceFoundException e) {
        log.debug("[{}] 资源不存在：{}", TraceIdHolder.current(), e.getResourcePath());
        return json(404, "NOT_FOUND", "资源不存在");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResult<Void>> onMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        log.warn("[{}] 方法不允许：{}", TraceIdHolder.current(), e.getMethod());
        return json(405, "METHOD_NOT_ALLOWED", "请求方法不允许：" + e.getMethod());
    }

    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<ApiResult<Void>> onNotAcceptable(HttpMediaTypeNotAcceptableException e) {
        log.warn("[{}] 不支持的响应类型：{}", TraceIdHolder.current(), e.getMessage());
        return json(406, "NOT_ACCEPTABLE", "不支持的 Accept 响应类型");
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ApiResult<Void>> onBadParam(Exception e) {
        String param = e instanceof MethodArgumentTypeMismatchException m ? m.getName()
                : ((MissingServletRequestParameterException) e).getParameterName();
        log.warn("[{}] 请求参数非法：{} - {}", TraceIdHolder.current(), param, e.getMessage());
        return json(400, "BAD_PARAM", "请求参数格式不正确：" + param);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResult<Void>> onUnsupportedMediaType(HttpMediaTypeNotSupportedException e) {
        log.warn("[{}] 不支持的媒体类型：{}", TraceIdHolder.current(), e.getContentType());
        return json(415, "UNSUPPORTED_MEDIA_TYPE", "请使用 Content-Type: application/json 并传入请求体");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResult<Void>> onIllegalArgument(IllegalArgumentException e) {
        log.warn("[{}] 参数非法：{}", TraceIdHolder.current(), e.getMessage());
        return json(400, "BAD_PARAM", e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Void>> onUnknown(Exception e) {
        log.error("[{}] 未预期异常", TraceIdHolder.current(), e);
        return json(500, "INTERNAL_ERROR", "服务器开小差了，请把 traceId 提供给客服");
    }
}
