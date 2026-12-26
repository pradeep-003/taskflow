package com.taskflow.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.dto.response.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Bounded, single-instance protection. Never trusts client-supplied forwarding headers. */
@Component
public class RequestProtectionFilter extends OncePerRequestFilter {
    private static final int MAX_BODY_BYTES = 16 * 1024;
    private static final long WINDOW_MILLIS = 60_000;
    private static final int MAX_KEYS = 10_000;
    private final ObjectMapper mapper;
    private final boolean rateLimitEnabled;
    private final Map<String, Counter> counters = new HashMap<>();
    private Counter globalRegistrations = new Counter(0, 0);
    private Counter globalLogins = new Counter(0, 0);

    public RequestProtectionFilter(ObjectMapper mapper, @Value("${app.rate-limit.enabled:true}") boolean rateLimitEnabled) {
        this.mapper = mapper;
        this.rateLimitEnabled = rateLimitEnabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        boolean post = "POST".equals(request.getMethod());
        boolean register = post && "/api/v1/auth/register".equals(path);
        boolean login = post && "/api/v1/auth/login".equals(path);
        if (rateLimitEnabled && (register || login) && !allow(request.getRemoteAddr(), register)) {
            response.setHeader("Retry-After", "60");
            writeError(response, request, 429, "Too many requests. Please try again later.");
            return;
        }
        if (path.startsWith("/api/v1/") && (post || "PUT".equals(request.getMethod()) || "PATCH".equals(request.getMethod()))) {
            if (request.getContentLengthLong() > MAX_BODY_BYTES) {
                writeError(response, request, 413, "Request body is too large");
                return;
            }
            byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
            if (body.length > MAX_BODY_BYTES) {
                writeError(response, request, 413, "Request body is too large");
                return;
            }
            chain.doFilter(new BodyRequest(request, body), response);
            return;
        }
        chain.doFilter(request, response);
    }

    private synchronized boolean allow(String address, boolean registration) {
        long now = System.currentTimeMillis();
        counters.entrySet().removeIf(entry -> now - entry.getValue().started >= WINDOW_MILLIS);
        String key = (registration ? "register:" : "login:") + address;
        Counter global = registration ? globalRegistrations : globalLogins;
        if (now - global.started >= WINDOW_MILLIS) global = new Counter(now, 0);
        Counter client = counters.get(key);
        if (client == null) {
            if (counters.size() >= MAX_KEYS) return false;
            client = new Counter(now, 0);
            counters.put(key, client);
        }
        if (registration) globalRegistrations = global; else globalLogins = global;
        if (client.count >= (registration ? 5 : 20) || global.count >= (registration ? 30 : 200)) return false;
        client.count++;
        global.count++;
        return true;
    }

    private void writeError(HttpServletResponse response, HttpServletRequest request, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), new ErrorResponse(Instant.now(), status, message, request.getRequestURI(), Map.of()));
    }

    private static final class Counter {
        final long started;
        int count;
        Counter(long started, int count) { this.started = started; this.count = count; }
    }

    private static final class BodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;
        BodyRequest(HttpServletRequest request, byte[] body) { super(request); this.body = body; }
        @Override public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override public boolean isFinished() { return input.available() == 0; }
                @Override public boolean isReady() { return true; }
                @Override public void setReadListener(ReadListener listener) { throw new UnsupportedOperationException("Async reads are not supported"); }
                @Override public int read() { return input.read(); }
            };
        }
        @Override public BufferedReader getReader() { return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8)); }
    }
}
