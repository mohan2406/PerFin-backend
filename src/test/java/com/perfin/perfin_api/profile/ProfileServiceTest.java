package com.perfin.perfin_api.profile;

import com.perfin.perfin_api.exception.ResourceNotFoundException;
import com.perfin.perfin_api.profile.dto.ProfileGetResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProfileService")
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;

    @InjectMocks
    private ProfileService profileService;

    @Test
    @DisplayName("should return profile when user exists")
    void should_returnProfile_when_userExists() {
        UUID userId = UUID.randomUUID();
        ProfileGetResponse expected = new ProfileGetResponse("Alice", "alice@example.com");
        when(profileRepository.findProfileByUserId(userId)).thenReturn(Optional.of(expected));

        ProfileGetResponse actual = profileService.getProfileOfUser(userId);

        assertThat(actual).isEqualTo(expected);
    }

    @Test
    @DisplayName("should throw ResourceNotFoundException when user profile is missing")
    void should_throwNotFound_when_userDoesNotExist() {
        UUID userId = UUID.randomUUID();
        when(profileRepository.findProfileByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileService.getProfileOfUser(userId))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("User not found");
    }
}
