package com.perfin.perfin_api.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("JwtAuthenticationEntryPoint")
class JwtAuthenticationEntryPointTest {

    private final JwtAuthenticationEntryPoint entryPoint = new JwtAuthenticationEntryPoint();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("should write 401 JSON error response with request path")
    void should_writeUnauthorizedJsonBody_when_commenceCalled() throws IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/users/me/profiles");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new InsufficientAuthenticationException("Missing auth"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);

        JsonNode json = objectMapper.readTree(response.getContentAsString());
        assertThat(json.get("status").asInt()).isEqualTo(401);
        assertThat(json.get("error").asString()).isEqualTo("Unauthorized");
        assertThat(json.get("message").asString()).isEqualTo("Unauthorized, Sign in again");
        assertThat(json.get("path").asString()).isEqualTo("/api/v1/users/me/profiles");
        assertThat(json.get("timestamp").asString()).isNotBlank();
    }
}
