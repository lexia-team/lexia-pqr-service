package com.lexia.pqr.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Optional protection for internal traffic. When app.security.gateway-token
 * (env var GATEWAY_TOKEN) is set, /api/** requests must carry the same value in the
 * X-Gateway-Token header sent by the API Gateway. When empty (default) the filter is disabled.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class GatewayTokenFilter extends OncePerRequestFilter {

    public static final String TOKEN_HEADER = "X-Gateway-Token";

    private final String expectedToken;

    public GatewayTokenFilter(@Value("${app.security.gateway-token:}") String expectedToken) {
        this.expectedToken = expectedToken;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return expectedToken == null || expectedToken.isBlank()
                || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String provided = request.getHeader(TOKEN_HEADER);
        boolean valid = provided != null && MessageDigest.isEqual(
                provided.getBytes(StandardCharsets.UTF_8), expectedToken.getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"status\":401,\"error\":\"Unauthorized\","
                    + "\"message\":\"Missing or invalid gateway token\",\"path\":\""
                    + request.getRequestURI() + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
