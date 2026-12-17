package com.perfin.perfin_api.auth;

import com.perfin.perfin_api.auth.dto.UserLoginRequest;
import com.perfin.perfin_api.auth.dto.UserLoginResponse;
import com.perfin.perfin_api.auth.dto.UserRegisterRequest;
import com.perfin.perfin_api.security.RefreshCookieFactory;
import com.perfin.perfin_api.security.RefreshTokenService;
import com.perfin.perfin_api.security.dto.RefreshResult;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final RefreshCookieFactory refreshCookieFactory;
    private final RefreshTokenService refreshTokenService;

    public AuthController(AuthService authService, RefreshCookieFactory refreshCookieFactory, RefreshTokenService refreshTokenService) {
        this.authService = authService;
        this.refreshCookieFactory = refreshCookieFactory;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@Valid @RequestBody UserRegisterRequest user) {
        return ResponseEntity.ok(authService.createUser(user));
    }

    @PostMapping("/login")
    public ResponseEntity<UserLoginResponse> login(@Valid @RequestBody UserLoginRequest userReq) {
        String[] res = authService.loginUser(userReq);
        String accessToken = res[0];
        String refreshToken = res[1];
        ResponseCookie cookie = refreshCookieFactory.create(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new UserLoginResponse(accessToken));
    }

    @PostMapping("/refresh")
    public ResponseEntity<UserLoginResponse> refresh(@CookieValue("refresh_token") String refreshToken) {
        RefreshResult res = refreshTokenService.rotateRefreshToken(refreshToken);
        ResponseCookie cookie = refreshCookieFactory.create(res.newRawToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new UserLoginResponse(res.accessToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@CookieValue(name = "refresh_token", required = false) String refreshToken) {
        refreshTokenService.revokeRefreshToken(refreshToken);
        ResponseCookie cookie = refreshCookieFactory.clear();
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }
}
