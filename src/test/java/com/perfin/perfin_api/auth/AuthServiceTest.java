package com.perfin.perfin_api.auth;

import com.perfin.perfin_api.auth.dto.UserLoginRequest;
import com.perfin.perfin_api.auth.dto.UserRegisterRequest;
import com.perfin.perfin_api.auth.model.AppUser;
import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.security.JwtService;
import com.perfin.perfin_api.security.RefreshTokenService;
import com.perfin.perfin_api.security.dto.IssuedRefreshToken;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock
    private AuthRepository authRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthService authService;

    @Nested
    @DisplayName("createUser")
    class CreateUser {

        @Test
        @DisplayName("should encode password and create user when email is not registered")
        void should_createUser_when_emailDoesNotExist() {
            UserRegisterRequest request = new UserRegisterRequest("Alice", "alice@example.com", "PlainPass123");
            when(authRepository.existsByEmail("alice@example.com")).thenReturn(false);
            when(passwordEncoder.encode("PlainPass123")).thenReturn("$2a$encoded");

            Map<String, String> response = authService.createUser(request);

            assertThat(response).containsEntry("message", "user registered successfully");
            assertThat(request.getPassword()).isEqualTo("$2a$encoded");
            verify(authRepository).createUser(request);
        }

        @Test
        @DisplayName("should throw ResourceConflictException when email is already registered")
        void should_throwConflict_when_emailAlreadyExists() {
            UserRegisterRequest request = new UserRegisterRequest("Alice", "alice@example.com", "PlainPass123");
            when(authRepository.existsByEmail("alice@example.com")).thenReturn(true);

            assertThatThrownBy(() -> authService.createUser(request))
                    .isInstanceOf(ResourceConflictException.class)
                    .hasMessage("user already registered");

            verify(passwordEncoder, never()).encode(any());
            verify(authRepository, never()).createUser(any());
        }
    }

    @Nested
    @DisplayName("loginUser")
    class LoginUser {

        @Test
        @DisplayName("should return access and refresh tokens when credentials are valid")
        void should_returnTokens_when_credentialsAreValid() {
            UUID userId = UUID.randomUUID();
            UserLoginRequest request = new UserLoginRequest("alice@example.com", "PlainPass123");
            AppUser user = new AppUser(
                    userId,
                    "Alice",
                    "alice@example.com",
                    "$2a$encoded",
                    Instant.now(),
                    Instant.now()
            );

            when(authRepository.findUserByEmail("alice@example.com")).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("PlainPass123", "$2a$encoded")).thenReturn(true);
            when(jwtService.generateAccessToken(userId.toString())).thenReturn("jwt-access-token");
            when(refreshTokenService.createRefreshToken(userId))
                    .thenReturn(new IssuedRefreshToken("raw-refresh-token", Instant.now().plusSeconds(3600)));

            String[] tokens = authService.loginUser(request);

            assertThat(tokens).containsExactly("jwt-access-token", "raw-refresh-token");
        }

        @Test
        @DisplayName("should throw InvalidRequestException when user email is not found")
        void should_throwInvalidRequest_when_userNotFound() {
            UserLoginRequest request = new UserLoginRequest("missing@example.com", "PlainPass123");
            when(authRepository.findUserByEmail("missing@example.com")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.loginUser(request))
                    .isInstanceOf(InvalidRequestException.class)
                    .hasMessage("The email and/or password provided are not valid.");

            verifyNoInteractions(passwordEncoder, jwtService, refreshTokenService);
        }

        @Test
        @DisplayName("should throw InvalidRequestException when password does not match")
        void should_throwInvalidRequest_when_passwordMismatch() {
            UUID userId = UUID.randomUUID();
            UserLoginRequest request = new UserLoginRequest("alice@example.com", "WrongPass123");
            AppUser user = new AppUser(
                    userId,
                    "Alice",
                    "alice@example.com",
                    "$2a$encoded",
                    Instant.now(),
                    Instant.now()
            );

            when(authRepository.findUserByEmail("alice@example.com")).thenReturn(Optional.of(user));
            when(passwordEncoder.matches("WrongPass123", "$2a$encoded")).thenReturn(false);

            assertThatThrownBy(() -> authService.loginUser(request))
                    .isInstanceOf(InvalidRequestException.class)
                    .hasMessage("The email and/or password provided are not valid.");

            verifyNoInteractions(jwtService, refreshTokenService);
        }
    }
}
