package com.example.videogametriviaapi;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Protects every request that changes data (POST, PUT, DELETE). Those must carry the secret
 * key in an "X-API-Key" header. Reading data (GET) stays open to everyone.
 *
 * If no key is configured, changes are refused outright, so forgetting to set API_KEY can
 * never leave the API open.
 */
@Component
public class ApiKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-API-Key";

    private static final Logger log = LoggerFactory.getLogger(ApiKeyFilter.class);
    private static final Set<String> READ_ONLY_METHODS = Set.of("GET", "HEAD", "OPTIONS");
    private static final String UNAUTHORIZED_BODY =
            "{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"A valid X-API-Key header is required to change data\"}";

    private final String expectedKey;

    public ApiKeyFilter(ApiKeyProperties properties) {
        this.expectedKey = properties.apiKey() == null ? "" : properties.apiKey().strip();
        if (expectedKey.isEmpty()) {
            log.warn("API_KEY is not set: every add, update and delete request will be rejected.");
        }
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (READ_ONLY_METHODS.contains(request.getMethod()) || isAuthorized(request)) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("application/json");
        response.getWriter().write(UNAUTHORIZED_BODY);
    }

    private boolean isAuthorized(HttpServletRequest request) {
        String provided = request.getHeader(HEADER);
        if (expectedKey.isEmpty() || provided == null) {
            return false;
        }
        // Compares every byte even on a mismatch, so response timing doesn't hint at the key.
        return MessageDigest.isEqual(
                expectedKey.getBytes(StandardCharsets.UTF_8),
                provided.strip().getBytes(StandardCharsets.UTF_8));
    }
}
