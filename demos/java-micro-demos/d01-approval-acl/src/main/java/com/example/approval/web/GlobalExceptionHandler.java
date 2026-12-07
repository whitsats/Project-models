package com.example.approval.web;

import com.example.approval.support.BizException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常出口：业务异常按它自己的状态码返回，未知异常统一 500 并打全栈。
 * 效果是前端永远只解析一种壳，不用在每个 Controller 里写 try/catch。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<ApiResult<Void>> onBiz(BizException e) {
        // 业务拦截属于「预期内」，打 warn 就够了，别把日志刷成 error 麻痹值班同学
        log.warn("[{}] 业务拦截 {} - {}", TraceIdHolder.current(), e.code(), e.getMessage());
        return ResponseEntity.status(e.status()).body(ApiResult.fail(e.status(), e.code(), e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResult<Void>> onUnreadable(HttpMessageNotReadableException e) {
        // 请求体坏了是「调用方的问题」，返回 400 而不是 500：别让监控把脏数据算成服务端故障
        log.warn("[{}] 请求体解析失败：{}", TraceIdHolder.current(), e.getMostSpecificCause().getMessage());
        return ResponseEntity.badRequest().body(ApiResult.fail(400, "BAD_JSON", "请求体格式不正确（JSON 解析失败）"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResult<Void>> onUnknown(Exception e) {
        // 未知异常必须带 traceId 打全栈：线上只回一句「服务器开小差了」，排查全靠这个号
        log.error("[{}] 未预期异常", TraceIdHolder.current(), e);
        return ResponseEntity.internalServerError()
                .body(ApiResult.fail(500, "INTERNAL_ERROR", "服务器开小差了，请把 traceId 提供给客服"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResult<Void>> onMissingResource(NoResourceFoundException e) {
        // 静态资源缺失（favicon.ico、拼错的路径）是 404，不该被上面的兜底 handler 打成 500 + ERROR 全栈
        log.debug("[{}] 资源不存在：{}", TraceIdHolder.current(), e.getResourcePath());
        return ResponseEntity.status(404).body(ApiResult.fail(404, "NOT_FOUND", "资源不存在"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResult<Void>> onMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        // 用错方法（GET 调 POST 接口）是 405，不是服务端故障
        log.warn("[{}] 方法不允许：{}", TraceIdHolder.current(), e.getMethod());
        return ResponseEntity.status(405).body(ApiResult.fail(405, "METHOD_NOT_ALLOWED", "请求方法不允许：" + e.getMethod()));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<ApiResult<Void>> onBadParam(Exception e) {
        // 路径参数或查询参数类型不匹配/缺失（如 limit=abc、id=abc）是调用方问题，返 400 不返 500
        String param = e instanceof MethodArgumentTypeMismatchException m ? m.getName()
                : ((MissingServletRequestParameterException) e).getParameterName();
        log.warn("[{}] 请求参数非法：{} - {}", TraceIdHolder.current(), param, e.getMessage());
        return ResponseEntity.badRequest().body(ApiResult.fail(400, "BAD_PARAM", "请求参数格式不正确：" + param));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResult<Void>> onUnsupportedMediaType(HttpMediaTypeNotSupportedException e) {
        // 缺少或传错 Content-Type（如未传 application/json）是调用方问题，返 415 不返 500
        log.warn("[{}] 不支持的媒体类型：{}", TraceIdHolder.current(), e.getContentType());
        return ResponseEntity.status(415)
                .body(ApiResult.fail(415, "UNSUPPORTED_MEDIA_TYPE", "请使用 Content-Type: application/json 并传入请求体"));
    }
}
