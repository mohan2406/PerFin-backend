package com.perfin.perfin_api.profile;

import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.profile.dto.ProfileGetResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class ProfileService {
    private final ProfileRepository profileRepository;

    public ProfileGetResponse getProfileOfUser(UUID appUserId) {
        Optional<ProfileGetResponse> optionalProfileGetResponse = profileRepository.findProfileByUserId(appUserId);
        if (optionalProfileGetResponse.isEmpty()) {
            throw new ResourceNotFoundException("User not found");
        }

        return optionalProfileGetResponse.get();
    }
}
