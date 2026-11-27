package com.macropadsmaker.security;

import com.macropadsmaker.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Limitador por ventana deslizante (1 min): login/registro por IP y generación CAD por IP. */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final ConcurrentHashMap<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final int genLimit;

    public RateLimitFilter(AppProperties props) { this.genLimit = props.cad().maxGenerationsPerMinute(); }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String p = req.getRequestURI();
        int limit = -1;
        String bucket = null;
        if (p.startsWith("/api/auth/login") || p.startsWith("/api/auth/register")) { limit = 10; bucket = "auth"; }
        else if (p.equals("/api/generate") && "POST".equals(req.getMethod())) { limit = genLimit; bucket = "gen"; }
        if (limit > 0 && !allow(bucket + ":" + req.getRemoteAddr(), limit)) {
            res.setStatus(429);
            res.setContentType("application/json");
            res.getWriter().write("{\"error\":\"Demasiadas solicitudes, espera un minuto\"}");
            return;
        }
        chain.doFilter(req, res);
    }

    private boolean allow(String key, int limit) {
        long now = System.currentTimeMillis();
        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && now - q.peekFirst() > 60_000) q.pollFirst();
            if (q.size() >= limit) return false;
            q.addLast(now);
            return true;
        }
    }
}
