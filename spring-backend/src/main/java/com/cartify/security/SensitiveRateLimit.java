package com.cartify.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Bounded, single-instance fixed-window limits keyed by the socket peer. */
public final class SensitiveRateLimit extends OncePerRequestFilter {
    private static final Set<String> PATHS = Set.of("/api/auth/login", "/api/auth/register");
    private static final int MAX_KEYS = 10_000;
    private final Map<String, Integer> counts = new HashMap<>();
    private final Clock clock;
    private final int limit;
    private long window = -1;

    public SensitiveRateLimit(Clock clock, int limit) {
        if (limit < 1) throw new IllegalArgumentException("Authentication rate limit must be positive");
        this.clock = clock;
        this.limit = limit;
    }

    synchronized boolean allow(String key) {
        long current = clock.instant().getEpochSecond() / 60;
        if (current != window) {
            counts.clear();
            window = current;
        }
        int count = counts.getOrDefault(key, 0);
        if (count >= limit || (count == 0 && counts.size() >= MAX_KEYS)) return false;
        counts.put(key, count + 1);
        return true;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(request.getMethod()) && PATHS.contains(request.getServletPath())
                && !allow(request.getRemoteAddr() + ":" + request.getServletPath())) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Too many authentication attempts\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
