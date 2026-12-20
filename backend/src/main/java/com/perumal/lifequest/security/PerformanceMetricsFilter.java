package com.perumal.lifequest.security;

import com.perumal.lifequest.service.PerformanceMetricsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.io.PrintWriter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 5)
public class PerformanceMetricsFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(PerformanceMetricsFilter.class);
    private final PerformanceMetricsService metricsService;

    public PerformanceMetricsFilter(PerformanceMetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }
        long startNs = System.nanoTime();
        ServerTimingResponseWrapper wrapped = new ServerTimingResponseWrapper(response, startNs);
        try {
            filterChain.doFilter(request, wrapped);
        } finally {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            wrapped.ensureHeader(durationMs);
            String uri = request.getRequestURI();
            int status = response.getStatus();
            metricsService.recordRequest(request.getMethod(), uri, durationMs, status);
            if (durationMs >= 500L) {
                log.warn("SLOW_API {} {} status={} durationMs={}", request.getMethod(), uri, status, durationMs);
            }
        }
    }

    /** Zero-buffering wrapper that stamps Server-Timing immediately before the first body write or flush. */
    private static final class ServerTimingResponseWrapper extends HttpServletResponseWrapper {
        private final long startNs;
        private boolean stamped = false;

        ServerTimingResponseWrapper(HttpServletResponse response, long startNs) {
            super(response);
            this.startNs = startNs;
        }

        void ensureHeader(long durationMs) {
            if (!stamped && !isCommitted()) {
                setHeader("Server-Timing", "app;dur=" + durationMs);
                stamped = true;
            }
        }

        private void stampNow() {
            ensureHeader((System.nanoTime() - startNs) / 1_000_000L);
        }

        @Override
        public ServletOutputStream getOutputStream() throws IOException {
            ServletOutputStream out = super.getOutputStream();
            return new ServletOutputStream() {
                @Override public boolean isReady() { return out.isReady(); }
                @Override public void setWriteListener(WriteListener listener) { out.setWriteListener(listener); }
                @Override public void write(int b) throws IOException { stampNow(); out.write(b); }
                @Override public void write(byte[] b) throws IOException { stampNow(); out.write(b); }
                @Override public void write(byte[] b, int off, int len) throws IOException { stampNow(); out.write(b, off, len); }
                @Override public void flush() throws IOException { stampNow(); out.flush(); }
                @Override public void close() throws IOException { stampNow(); out.close(); }
            };
        }

        @Override
        public PrintWriter getWriter() throws IOException {
            stampNow();
            return super.getWriter();
        }

        @Override
        public void flushBuffer() throws IOException {
            stampNow();
            super.flushBuffer();
        }
    }
}
