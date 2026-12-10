package com.wanderlist.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-client fixed-window rate limits for endpoints worth protecting: login and registration
 * (password guessing) and place search (paid provider quota). In-memory, so per instance.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RateLimitFilter extends OncePerRequestFilter {

    private record Rule(String method, String pathPrefix, String bucket, int limit, long windowMillis) {}

    private static final List<Rule> RULES = List.of(
            new Rule("POST", "/api/v1/auth/login", "login", 10, 60_000),
            new Rule("POST", "/api/v1/auth/register", "register", 5, 60_000),
            new Rule("GET", "/api/v1/places/search", "places", 30, 60_000),
            new Rule("GET", "/api/v1/places/nearby", "places", 30, 60_000),
            new Rule("POST", "/api/v1/visits/", "upload", 60, 60_000));

    private static final class Window {
        long start;
        int count;
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final boolean enabled;

    public RateLimitFilter(@Value("${wanderlist.rate-limit.enabled:true}") boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Rule rule = enabled ? match(request) : null;
        if (rule != null && !allow(rule.bucket() + "|" + request.getRemoteAddr(), rule)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(rule.windowMillis() / 1000));
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write("{\"title\":\"Too many requests\",\"status\":429,"
                    + "\"detail\":\"You're going a bit fast. Please wait a minute and try again.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static Rule match(HttpServletRequest request) {
        String path = request.getRequestURI();
        for (Rule rule : RULES) {
            if (rule.method().equals(request.getMethod()) && path.startsWith(rule.pathPrefix())) {
                return rule;
            }
        }
        return null;
    }

    private boolean allow(String key, Rule rule) {
        if (windows.size() > 50_000) {
            windows.clear();
        }
        Window window = windows.computeIfAbsent(key, k -> new Window());
        synchronized (window) {
            long now = System.currentTimeMillis();
            if (now - window.start > rule.windowMillis()) {
                window.start = now;
                window.count = 0;
            }
            return ++window.count <= rule.limit();
        }
    }
}
