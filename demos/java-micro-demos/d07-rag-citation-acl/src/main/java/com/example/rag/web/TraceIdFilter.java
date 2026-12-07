package com.example.rag.web;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * 每个请求进门先发一个链路号：放进 MDC 让日志自动带上，回写响应头方便对号入座。
 */
@Component
@Order(1)
public class TraceIdFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String incoming = request instanceof HttpServletRequest http ? http.getHeader("X-Trace-Id") : null;
        String traceId = incoming != null && incoming.matches("[A-Za-z0-9._-]{1,64}")
                ? incoming : "tr-" + UUID.randomUUID().toString().substring(0, 8);
        MDC.put(TraceIdHolder.KEY, traceId);
        if (response instanceof HttpServletResponse http) {
            http.setHeader("X-Trace-Id", traceId);
        }
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(TraceIdHolder.KEY);
        }
    }
}
