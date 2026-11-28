package com.lexia.pqr.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class FiltersTest {

    @Test
    @DisplayName("RequestTraceFilter generates a traceId and reuses an incoming X-Request-Id")
    void traceFilter() throws Exception {
        MockHttpServletResponse generated = new MockHttpServletResponse();
        new RequestTraceFilter().doFilter(new MockHttpServletRequest("GET", "/api/v1/pqrs"),
                generated, new MockFilterChain());
        assertThat(generated.getHeader(RequestTraceFilter.TRACE_HEADER)).isNotBlank();

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/pqrs");
        request.addHeader(RequestTraceFilter.TRACE_HEADER, "abc-123");
        MockHttpServletResponse reused = new MockHttpServletResponse();
        new RequestTraceFilter().doFilter(request, reused, new MockFilterChain());
        assertThat(reused.getHeader(RequestTraceFilter.TRACE_HEADER)).isEqualTo("abc-123");
    }

    @Test
    @DisplayName("GatewayTokenFilter is disabled when no token is configured")
    void gatewayDisabledByDefault() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new GatewayTokenFilter("").doFilter(new MockHttpServletRequest("GET", "/api/v1/pqrs"),
                response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("GatewayTokenFilter rejects /api requests without a valid token")
    void gatewayRejectsMissingToken() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        new GatewayTokenFilter("secret").doFilter(new MockHttpServletRequest("GET", "/api/v1/pqrs"),
                response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(401);

        MockHttpServletRequest wrong = new MockHttpServletRequest("GET", "/api/v1/pqrs");
        wrong.addHeader(GatewayTokenFilter.TOKEN_HEADER, "nope");
        MockHttpServletResponse wrongResponse = new MockHttpServletResponse();
        new GatewayTokenFilter("secret").doFilter(wrong, wrongResponse, new MockFilterChain());
        assertThat(wrongResponse.getStatus()).isEqualTo(401);
    }

    @Test
    @DisplayName("GatewayTokenFilter accepts a valid token and ignores non-API paths")
    void gatewayAcceptsValidToken() throws Exception {
        MockHttpServletRequest valid = new MockHttpServletRequest("GET", "/api/v1/pqrs");
        valid.addHeader(GatewayTokenFilter.TOKEN_HEADER, "secret");
        MockHttpServletResponse validResponse = new MockHttpServletResponse();
        new GatewayTokenFilter("secret").doFilter(valid, validResponse, new MockFilterChain());
        assertThat(validResponse.getStatus()).isEqualTo(200);

        MockHttpServletResponse health = new MockHttpServletResponse();
        new GatewayTokenFilter("secret").doFilter(new MockHttpServletRequest("GET", "/actuator/health"),
                health, new MockFilterChain());
        assertThat(health.getStatus()).isEqualTo(200);
    }
}
