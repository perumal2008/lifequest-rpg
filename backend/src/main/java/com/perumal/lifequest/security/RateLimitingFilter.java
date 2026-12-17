package com.perumal.lifequest.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.perumal.lifequest.common.ApiResponse;
import com.perumal.lifequest.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitingFilter extends OncePerRequestFilter {

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final Map<String, Deque<Long>> requestWindows = new ConcurrentHashMap<>();

    public RateLimitingFilter(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/") || path.equals("/api/health")) {
            filterChain.doFilter(request, response);
            return;
        }

        String bucketType;
        int limit;
        if (path.startsWith("/api/auth/")) {
            bucketType = "AUTH";
            limit = properties.getSecurity().getAuthRateLimitPerMinute();
        } else if (path.startsWith("/api/ai/")) {
            bucketType = "AI";
            limit = properties.getSecurity().getAiRateLimitPerMinute();
        } else {
            bucketType = "API";
            limit = properties.getSecurity().getApiRateLimitPerMinute();
        }

        String key = bucketType + ":" + resolveClientKey(request);
        long now = System.currentTimeMillis();
        long cutoff = now - 60_000L;

        Deque<Long> window = requestWindows.computeIfAbsent(key, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (window) {
            while (!window.isEmpty() && window.peekFirst() < cutoff) {
                window.pollFirst();
            }
            if (window.size() >= limit) {
                allowed = false;
            } else {
                window.addLast(now);
                allowed = true;
            }
        }

        if (!allowed) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(),
                    ApiResponse.error("Rate limit exceeded for " + bucketType + " requests. Please retry shortly."));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveClientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
