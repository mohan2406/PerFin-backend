package com.perfin.perfin_api.auth;

import com.perfin.perfin_api.auth.dto.UserLoginRequest;
import com.perfin.perfin_api.auth.dto.UserRegisterRequest;
import com.perfin.perfin_api.config.SecurityConfig;
import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.exception.UnauthorizedException;
import com.perfin.perfin_api.exception_handler.GlobalExceptionHandler;
import com.perfin.perfin_api.security.JwtAuthenticationEntryPoint;
import com.perfin.perfin_api.security.JwtAuthenticationFilter;
import com.perfin.perfin_api.security.JwtService;
import com.perfin.perfin_api.security.RefreshCookieFactory;
import com.perfin.perfin_api.security.RefreshTokenService;
import com.perfin.perfin_api.security.dto.RefreshResult;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
@DisplayName("AuthController")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private RefreshCookieFactory refreshCookieFactory;

    @MockitoBean
    private RefreshTokenService refreshTokenService;

    @MockitoBean
    private JwtService jwtService;

    @Nested
    @DisplayName("POST /api/v1/auth/register")
    class Register {

        @Test
        @DisplayName("should return 200 OK when request is valid")
        void should_return200_when_validRegisterRequest() throws Exception {
            UserRegisterRequest req = new UserRegisterRequest("Alice", "alice@example.com", "StrongPass123");
            when(authService.createUser(any(UserRegisterRequest.class)))
                    .thenReturn(Map.of("message", "user registered successfully"));

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.message").value("user registered successfully"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when DTO validation fails")
        void should_return400_when_registerValidationFails() throws Exception {
            UserRegisterRequest req = new UserRegisterRequest("", "bad-email", "short");

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.error").value("Bad Request"))
                    .andExpect(jsonPath("$.path").value("/api/v1/auth/register"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when JSON body is malformed")
        void should_return400_when_malformedJson() throws Exception {
            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{not-valid-json"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("Malformed or unreadable request body"));
        }

        @Test
        @DisplayName("should return 409 Conflict when email already exists")
        void should_return409_when_emailAlreadyRegistered() throws Exception {
            UserRegisterRequest req = new UserRegisterRequest("Alice", "alice@example.com", "StrongPass123");
            when(authService.createUser(any(UserRegisterRequest.class)))
                    .thenThrow(new ResourceConflictException("user already registered"));

            mockMvc.perform(post("/api/v1/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.status").value(409))
                    .andExpect(jsonPath("$.message").value("user already registered"));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/login")
    class Login {

        @Test
        @DisplayName("should return 200 OK with access token and refresh cookie when credentials are valid")
        void should_return200AndCookie_when_validCredentials() throws Exception {
            UserLoginRequest req = new UserLoginRequest("alice@example.com", "StrongPass123");
            ResponseCookie cookie = ResponseCookie.from("refresh_token", "raw-refresh")
                    .httpOnly(true)
                    .sameSite("Strict")
                    .path("/api/v1/auth")
                    .maxAge(Duration.ofDays(7))
                    .build();

            when(authService.loginUser(any(UserLoginRequest.class)))
                    .thenReturn(new String[]{"access-jwt", "raw-refresh"});
            when(refreshCookieFactory.create("raw-refresh")).thenReturn(cookie);

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=raw-refresh")))
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                    .andExpect(jsonPath("$.accessToken").value("access-jwt"));
        }

        @Test
        @DisplayName("should return 400 Bad Request when credentials are invalid")
        void should_return400_when_invalidCredentials() throws Exception {
            UserLoginRequest req = new UserLoginRequest("alice@example.com", "WrongPass123");
            when(authService.loginUser(any(UserLoginRequest.class)))
                    .thenThrow(new InvalidRequestException("The email and/or password provided are not valid."));

            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.message").value("The email and/or password provided are not valid."));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/refresh")
    class Refresh {

        @Test
        @DisplayName("should return 200 OK with new access token and rotated cookie when refresh cookie is valid")
        void should_return200_when_refreshCookieValid() throws Exception {
            ResponseCookie rotatedCookie = ResponseCookie.from("refresh_token", "new-raw-refresh")
                    .httpOnly(true)
                    .sameSite("Strict")
                    .path("/api/v1/auth")
                    .maxAge(Duration.ofDays(7))
                    .build();

            when(refreshTokenService.rotateRefreshToken("old-raw-refresh"))
                    .thenReturn(new RefreshResult("new-raw-refresh", "new-access-jwt"));
            when(refreshCookieFactory.create("new-raw-refresh")).thenReturn(rotatedCookie);

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .cookie(new Cookie("refresh_token", "old-raw-refresh")))
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("refresh_token=new-raw-refresh")))
                    .andExpect(jsonPath("$.accessToken").value("new-access-jwt"));
        }

        @Test
        @DisplayName("should return 401 Unauthorized when refresh_token cookie is missing")
        void should_return401_when_refreshCookieMissing() throws Exception {
            mockMvc.perform(post("/api/v1/auth/refresh"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.error").value("Unauthorized"));
        }

        @Test
        @DisplayName("should return 401 Unauthorized when refresh token is invalid or revoked")
        void should_return401_when_refreshTokenUnauthorized() throws Exception {
            when(refreshTokenService.rotateRefreshToken("bad-token"))
                    .thenThrow(new UnauthorizedException("Unauthorized, Sign in again"));

            mockMvc.perform(post("/api/v1/auth/refresh")
                            .cookie(new Cookie("refresh_token", "bad-token")))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401))
                    .andExpect(jsonPath("$.message").value("Unauthorized, Sign in again"));
        }
    }

    @Nested
    @DisplayName("POST /api/v1/auth/logout")
    class Logout {

        @Test
        @DisplayName("should revoke token, clear cookie, and return 204 No Content when cookie is present")
        void should_return204AndClearCookie_when_cookiePresent() throws Exception {
            ResponseCookie cleared = ResponseCookie.from("refresh_token", "")
                    .httpOnly(true)
                    .path("/api/v1/auth")
                    .maxAge(0)
                    .build();
            when(refreshCookieFactory.clear()).thenReturn(cleared);

            mockMvc.perform(post("/api/v1/auth/logout")
                            .cookie(new Cookie("refresh_token", "raw-refresh")))
                    .andExpect(status().isNoContent())
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

            verify(refreshTokenService).revokeRefreshToken("raw-refresh");
        }

        @Test
        @DisplayName("should still clear cookie and return 204 No Content when cookie is absent")
        void should_return204AndClearCookie_when_cookieAbsent() throws Exception {
            ResponseCookie cleared = ResponseCookie.from("refresh_token", "")
                    .httpOnly(true)
                    .path("/api/v1/auth")
                    .maxAge(0)
                    .build();
            when(refreshCookieFactory.clear()).thenReturn(cleared);

            mockMvc.perform(post("/api/v1/auth/logout"))
                    .andExpect(status().isNoContent())
                    .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

            verify(refreshTokenService).revokeRefreshToken(null);
        }
    }
}
