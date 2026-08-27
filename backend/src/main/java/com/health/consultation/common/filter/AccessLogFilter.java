package com.health.consultation.common.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 接口访问日志过滤器：
 * 记录 方法 / 路径 / 查询参数 / 登录用户 / 响应状态 / 耗时；4xx/5xx 额外记录响应体便于排查。
 * 用户标识由 JwtInterceptor 写入 request attribute `loginUserId`。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AccessLogFilter extends OncePerRequestFilter {

    private static final int RESPONSE_BODY_LIMIT = 500;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long start = System.currentTimeMillis();
        ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        try {
            chain.doFilter(requestWrapper, responseWrapper);
        } finally {
            logAccess(requestWrapper, responseWrapper, start);
            // 关键：将缓存内容写回真实响应，否则响应体为空
            responseWrapper.copyBodyToResponse();
        }
    }

    private void logAccess(ContentCachingRequestWrapper request,
                           ContentCachingResponseWrapper response,
                           long start) {
        long cost = System.currentTimeMillis() - start;
        int status = response.getStatus();
        String query = request.getQueryString();
        String uri = query == null ? request.getRequestURI() : request.getRequestURI() + "?" + query;
        Object userId = request.getAttribute("loginUserId");

        if (status >= 400) {
            String body = readBody(response);
            log.warn("[AccessLog] {} {} user={} status={} cost={}ms body={}",
                    request.getMethod(), uri, userId, status, cost, body);
        } else {
            log.info("[AccessLog] {} {} user={} status={} cost={}ms",
                    request.getMethod(), uri, userId, status, cost);
        }
    }

    private String readBody(ContentCachingResponseWrapper response) {
        byte[] bytes = response.getContentAsByteArray();
        String body = new String(bytes, StandardCharsets.UTF_8);
        if (body.length() > RESPONSE_BODY_LIMIT) {
            body = body.substring(0, RESPONSE_BODY_LIMIT) + "...";
        }
        return body;
    }
}
