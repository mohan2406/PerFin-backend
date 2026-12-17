package com.perfin.perfin_api.auth;

import com.perfin.perfin_api.auth.dto.UserRegisterRequest;
import com.perfin.perfin_api.auth.model.AppUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class AuthRepository {
    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<AppUser> appUserRowMapper;

    public AuthRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.appUserRowMapper = (rs, _) ->  new AppUser(
                rs.getObject("app_user_id", UUID.class),
                rs.getString("name"),
                rs.getString("email"),
                rs.getString("password_hash"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getTimestamp("modified_at").toInstant()
        );
    }

    public boolean existsByEmail(String email) {
        String sql = "SELECT count(*) as cnt from app_user where email = ?";
        Integer cnt = jdbcTemplate.queryForObject(
                sql,
                Integer.class,
                email
        );
        return cnt != null && cnt > 0;
    }

    public Optional<AppUser> findUserByEmail(String email) {
        String sql = "SELECT * from app_user where email = ?";
        return Optional.of(jdbcTemplate.queryForObject(sql, appUserRowMapper, email));
    }

    public void createUser(UserRegisterRequest user) {
        String sql = "INSERT INTO app_user (name, email, password_hash) VALUES (?, ?, ?)";
        jdbcTemplate.update(sql, user.getName(), user.getEmail(), user.getPassword());
    }
}
