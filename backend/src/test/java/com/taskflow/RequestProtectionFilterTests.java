package com.taskflow;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.security.RequestProtectionFilter;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RequestProtectionFilterTests {
    private final RequestProtectionFilter filter = new RequestProtectionFilter(new ObjectMapper().findAndRegisterModules(), true);

    @Test
    void limitsRegistrationsAndIgnoresSpoofedForwardedAddresses() throws Exception {
        for (int i = 0; i < 6; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/register");
            request.setRemoteAddr("192.0.2.1");
            request.addHeader("X-Forwarded-For", "192.0.2." + i);
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, new MockFilterChain());
            assertThat(response.getStatus()).isEqualTo(i < 5 ? 200 : 429);
            if (i == 5) assertThat(response.getHeader("Retry-After")).isEqualTo("60");
        }
    }

    @Test
    void rejectsOversizedBodyEvenWithoutDeclaredContentLength() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/tasks") {
            @Override public long getContentLengthLong() { return -1; }
        };
        request.setContent("x".repeat(16 * 1024 + 1).getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        assertThat(response.getStatus()).isEqualTo(413);
        assertThat(response.getContentAsString()).contains("Request body is too large");
    }
}
