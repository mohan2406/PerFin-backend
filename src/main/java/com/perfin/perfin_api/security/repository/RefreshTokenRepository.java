package com.perfin.perfin_api.security.repository;

import com.perfin.perfin_api.security.model.RefreshToken;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class RefreshTokenRepository {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<RefreshToken> refreshTokenRowMapper;

    public RefreshTokenRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.refreshTokenRowMapper = (rs, _) -> {
            Timestamp t = rs.getTimestamp("revoked_at");
            return new RefreshToken(
                    rs.getObject("refresh_token_id", UUID.class),
                    rs.getObject("app_user_id", UUID.class),
                    rs.getString("token_hash"),
                    rs.getObject("family_id", UUID.class),
                    rs.getTimestamp("expires_at").toInstant(),
                    rs.getTimestamp("created_at").toInstant(),
                    (t == null) ? null : t.toInstant(),
                    rs.getObject("replaced_by", UUID.class)
            );
        };
    }

    public Optional<RefreshToken> findByTokenHashForUpdate(String tokenHash) {
        String sql = """
                SELECT * FROM refresh_token WHERE token_hash = ?
                """;

        List<RefreshToken> results = jdbcTemplate.query(sql, refreshTokenRowMapper, tokenHash);

        return results.stream().findFirst();
    }

    public UUID save(UUID userId, String tokenHash, UUID familyId, Instant expiresAt) {
        String sql = "INSERT INTO refresh_token(app_user_id, token_hash, family_id, expires_at) VALUES (?, ?, ?, ?) RETURNING refresh_token_id";
        return jdbcTemplate.queryForObject(sql, UUID.class, userId, tokenHash, familyId, Timestamp.from(expiresAt));
    }

    public void revoke(UUID id, Instant revokedAt, UUID replacedBy) {
        String sql = """
                UPDATE refresh_token SET revoked_at = ?, replaced_by = ?
                WHERE refresh_token_id = ? AND revoked_at IS NULL
                """;

        jdbcTemplate.update(sql, Timestamp.from(revokedAt), replacedBy, id);
    }

    public void revokeFamily(UUID familyId, Instant revokedAt) {
        String sql = """
                UPDATE refresh_token SET revoked_at = ?
                WHERE family_id = ? AND revoked_at IS NULL
                """;
        jdbcTemplate.update(sql, Timestamp.from(revokedAt), familyId);
    }

    public void revokeByTokenHash(String tokenHash) {
        String sql = """
                UPDATE refresh_token SET revoked_at = CURRENT_TIMESTAMP
                WHERE token_hash = ? AND revoked_at IS NULL
                """;
        jdbcTemplate.update(sql, tokenHash);
    }
}
