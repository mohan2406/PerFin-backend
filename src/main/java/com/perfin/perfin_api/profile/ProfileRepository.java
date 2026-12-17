package com.perfin.perfin_api.profile;

import com.perfin.perfin_api.profile.dto.ProfileGetResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Repository
public class ProfileRepository {
    private final JdbcTemplate jdbcTemplate;

    public Optional<ProfileGetResponse> findProfileByUserId(UUID appUserId) {
        String sql = """
                SELECT name, email
                FROM app_user
                WHERE app_user_id = ?
                """;

        return Optional.ofNullable(jdbcTemplate.queryForObject(
                sql,
                (rs, _) -> new ProfileGetResponse(
                        rs.getString("name"),
                        rs.getString("email")
                ),
                appUserId
        ));
    }
}
