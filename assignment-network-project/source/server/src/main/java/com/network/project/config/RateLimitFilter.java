package com.network.project.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private static final int MAX_REQUESTS_PER_MINUTE = 15;
    private static final long TIME_WINDOW_MS = 60 * 1000;

    private static class RequestCount {
        long timestamp;
        int count;

        RequestCount(long timestamp, int count) {
            this.timestamp = timestamp;
            this.count = count;
        }
    }

    private final Map<String, RequestCount> rateLimitMap = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String uri = request.getRequestURI();

        // Ap dung rate limit cho endpoint dang nhap
        if (uri.endsWith("/api/auth/login")) {
            String clientIp = getClientIp(request);
            String key = clientIp + ":" + uri;
            long now = System.currentTimeMillis();

            RequestCount reqCount = rateLimitMap.compute(key, (k, current) -> {
                if (current == null || (now - current.timestamp) > TIME_WINDOW_MS) {
                    return new RequestCount(now, 1);
                } else {
                    current.count++;
                    return current;
                }
            });

            if (reqCount.count > MAX_REQUESTS_PER_MINUTE) {
                log.warn("Rate limit exceeded for IP: {} on URI: {}", clientIp, uri);
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Ban da gui qua nhieu yeu cau. Vui long thu lai sau 1 phut.\"}");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private String getClientIp(HttpServletRequest request) {
        String xfHeader = request.getHeader("X-Forwarded-For");
        if (xfHeader == null || xfHeader.isEmpty()) {
            return request.getRemoteAddr();
        }
        return xfHeader.split(",")[0].trim();
    }
}
