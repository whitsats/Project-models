package com.example.approval.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * 每个请求进门先发一个链路号：
 * ① 放进 MDC，之后任何一行日志都自动带上它；
 * ② 回写响应头，前端 / 客服拿到报错截图就能报出号；
 * ③ finally 里必须清掉，线程池复用时否则会把上一单的号串到下一单。
 */
@Component
@Order(1)
public class TraceIdFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
    // #anchor:trace-id
        String traceId = "tr-" + UUID.randomUUID().toString().substring(0, 8);
        MDC.put(TraceIdHolder.KEY, traceId);
        if (response instanceof HttpServletResponse http) {
            http.setHeader("X-Trace-Id", traceId);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(TraceIdHolder.KEY);
    // #/anchor:trace-id
        }
    }
}
