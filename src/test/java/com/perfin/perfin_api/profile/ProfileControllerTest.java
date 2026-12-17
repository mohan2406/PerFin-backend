package com.perfin.perfin_api.profile;

import com.perfin.perfin_api.config.SecurityConfig;
import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.exception_handler.GlobalExceptionHandler;
import com.perfin.perfin_api.profile.dto.ProfileGetResponse;
import com.perfin.perfin_api.security.JwtAuthenticationEntryPoint;
import com.perfin.perfin_api.security.JwtAuthenticationFilter;
import com.perfin.perfin_api.security.JwtService;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProfileController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, GlobalExceptionHandler.class})
@DisplayName("ProfileController")
class ProfileControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @DisplayName("GET /api/v1/users/me/profiles should return 401 when unauthenticated")
    void should_return401_when_unauthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/users/me/profiles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("Unauthorized"))
                .andExpect(jsonPath("$.message").value("Unauthorized, Sign in again"))
                .andExpect(jsonPath("$.path").value("/api/v1/users/me/profiles"));
    }

    @Test
    @DisplayName("GET /api/v1/users/me/profiles should return 200 OK with user profile when Bearer JWT is valid")
    void should_returnProfile_when_authenticatedWithBearerToken() throws Exception {
        UUID userId = UUID.randomUUID();
        Claims claims = mock(Claims.class);
        when(claims.getSubject()).thenReturn(userId.toString());
        when(jwtService.validateAndExtractClaims("valid-token")).thenReturn(claims);
        when(profileService.getProfileOfUser(userId))
                .thenReturn(new ProfileGetResponse("Alice", "alice@example.com"));

        mockMvc.perform(get("/api/v1/users/me/profiles")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Alice"))
                .andExpect(jsonPath("$.email").value("alice@example.com"));
    }

    @Test
    @DisplayName("GET /api/v1/users/me/profiles should return 404 Not Found when profile does not exist")
    void should_return404_when_profileNotFound() throws Exception {
        UUID userId = UUID.randomUUID();
        when(profileService.getProfileOfUser(userId))
                .thenThrow(new ResourceNotFoundException("User not found"));

        mockMvc.perform(get("/api/v1/users/me/profiles")
                        .with(user(userId.toString())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found"));
    }
}
