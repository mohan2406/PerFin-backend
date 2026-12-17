package com.perfin.perfin_api.auth;

import com.perfin.perfin_api.auth.dto.UserLoginRequest;
import com.perfin.perfin_api.auth.dto.UserRegisterRequest;
import com.perfin.perfin_api.auth.model.AppUser;
import com.perfin.perfin_api.exception.InvalidRequestException;
import com.perfin.perfin_api.exception.ResourceConflictException;
import com.perfin.perfin_api.security.JwtService;
import com.perfin.perfin_api.security.RefreshTokenService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class AuthService {
    private final AuthRepository authRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Transactional
    public Map<String, String> createUser(@NonNull UserRegisterRequest userReq) {
        if (authRepository.existsByEmail(userReq.getEmail())) {
            throw new ResourceConflictException("user already registered");
        }

        userReq.setPassword(passwordEncoder.encode(userReq.getPassword()));
        authRepository.createUser(userReq);
        return Map.of("message", "user registered successfully");
    }

    @Transactional
    public String[] loginUser(@NonNull UserLoginRequest userReq) {
        Optional<AppUser> optionalAppUser = authRepository.findUserByEmail(userReq.getEmail());
        if (optionalAppUser.isEmpty()) {
            throw new InvalidRequestException("The email and/or password provided are not valid.");
        }

        AppUser appUser = optionalAppUser.get();

        if (!passwordEncoder.matches(userReq.getPassword(), appUser.getPasswordHash())) {
            throw new InvalidRequestException("The email and/or password provided are not valid.");
        }

        UUID appUserId = appUser.getAppUserId();

        String accessToken = jwtService.generateAccessToken(appUserId.toString());

        var refreshToken = refreshTokenService.createRefreshToken(appUserId);


        return new String[]{accessToken, refreshToken.rawToken()};
    }
}
