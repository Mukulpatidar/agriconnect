package com.agriconnect.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sliding-window IP rate limiter for sensitive auth endpoints (login + OTP).
 * Returns HTTP 429 JSON without leaking internal details.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MILLIS = 60_000L;

    private final int loginPerMinute;
    private final int otpPerMinute;
    private final Map<String, Deque<Long>> buckets = new ConcurrentHashMap<>();

    public AuthRateLimitFilter(
            @Value("${app.security.rate-limit.login-per-min:60}") int loginPerMinute,
            @Value("${app.security.rate-limit.otp-per-min:15}") int otpPerMinute) {
        this.loginPerMinute = Math.max(1, loginPerMinute);
        this.otpPerMinute = Math.max(1, otpPerMinute);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        String path = request.getRequestURI();
        int limit;
        String bucketPrefix;
        if ("/api/auth/login".equals(path)) {
            limit = loginPerMinute;
            bucketPrefix = "login:";
        } else if ("/api/auth/otp/request".equals(path) || "/api/auth/otp/verify".equals(path)) {
            limit = otpPerMinute;
            bucketPrefix = "otp:";
        } else {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = bucketPrefix + resolveClientIp(request);
        if (!allow(clientKey, limit)) {
            response.setStatus(429);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"timestamp\":\"" + Instant.now() + "\",\"status\":429,\"error\":\"Too Many Requests\","
                            + "\"message\":\"Too many requests. Please wait a minute and try again. / बहुत अधिक प्रयास। कृपया एक मिनट बाद फिर कोशिश करें।\"}"
            );
            return;
        }
        filterChain.doFilter(request, response);
    }

    boolean allow(String key, int maxPerWindow) {
        long now = System.currentTimeMillis();
        long cutoff = now - WINDOW_MILLIS;
        Deque<Long> timestamps = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() < cutoff) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxPerWindow) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String remote = request.getRemoteAddr();
        return remote == null ? "unknown" : remote;
    }
}
