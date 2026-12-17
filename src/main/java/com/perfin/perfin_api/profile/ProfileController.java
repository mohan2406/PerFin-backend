package com.perfin.perfin_api.profile;

import com.perfin.perfin_api.profile.dto.ProfileGetResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/users/me/profiles")
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<ProfileGetResponse> getMyProfileDetails(Authentication authentication) {
        UUID appUserId = UUID.fromString(authentication.getName());
        return ResponseEntity.ok()
                .body(profileService.getProfileOfUser(appUserId));
    }
}
