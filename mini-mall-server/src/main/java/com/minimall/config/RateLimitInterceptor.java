package com.minimall.config;

import com.minimall.common.ErrorCode;
import com.minimall.common.Result;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter (5 req/s per IP).
 * For production, replace with Redis-based (Bucket4j + Redis).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;
    private final Map<String, SlidingWindow> windows = new ConcurrentHashMap<>();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String ip = getClientIp(request);
        SlidingWindow window = windows.computeIfAbsent(ip, k -> new SlidingWindow());

        if (!window.allow()) {
            log.warn("Rate limit exceeded: ip={}, uri={}", ip, request.getRequestURI());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    Result.fail(ErrorCode.RATE_LIMIT.getCode(), ErrorCode.RATE_LIMIT.getMessage())));
            return false;
        }
        return true;
    }

    private String getClientIp(HttpServletRequest request) {
        // X-Forwarded-For / X-Real-IP are client-spoofable — an attacker can rotate
        // them to bypass per-IP limits. Only trust them when the direct peer is a
        // known proxy (loopback, i.e. nginx on the same host); otherwise use the
        // real remote address.
        String remote = request.getRemoteAddr();
        if (isTrustedProxy(remote)) {
            String fwd = request.getHeader("X-Forwarded-For");
            if (fwd != null && !fwd.isBlank()) {
                return fwd.split(",")[0].trim();
            }
            String real = request.getHeader("X-Real-IP");
            if (real != null && !real.isBlank()) {
                return real.trim();
            }
        }
        return remote != null ? remote : "unknown";
    }

    private boolean isTrustedProxy(String ip) {
        return "127.0.0.1".equals(ip) || "0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip);
    }

    private static class SlidingWindow {
        private final AtomicInteger counter = new AtomicInteger(0);
        private volatile long windowStart = System.currentTimeMillis();
        private static final int MAX_REQUESTS = 10;
        private static final long WINDOW_MS = 1_000;

        boolean allow() {
            long now = System.currentTimeMillis();
            if (now - windowStart > WINDOW_MS) {
                synchronized (this) {
                    if (now - windowStart > WINDOW_MS) {
                        windowStart = now;
                        counter.set(0);
                    }
                }
            }
            return counter.incrementAndGet() <= MAX_REQUESTS;
        }
    }
}
