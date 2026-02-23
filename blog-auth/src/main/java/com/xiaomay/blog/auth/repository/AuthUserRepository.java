package com.xiaomay.blog.auth.repository;

import com.xiaomay.blog.auth.model.AuthUserEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
public class AuthUserRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AuthUserRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<AuthUserEntity> findByUsername(String username) {
        String sql = """
                SELECT id, username, password_hash, nickname, email, role, status, created_at, updated_at
                FROM blog_user
                WHERE username = :username
                LIMIT 1
                """;
        List<AuthUserEntity> users = jdbcTemplate.query(
                sql,
                new MapSqlParameterSource("username", username),
                this::mapRow
        );
        if (users.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(users.get(0));
    }

    public Optional<AuthUserEntity> findByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String sql = """
                SELECT id, username, password_hash, nickname, email, role, status, created_at, updated_at
                FROM blog_user
                WHERE email = :email
                LIMIT 1
                """;
        List<AuthUserEntity> users = jdbcTemplate.query(
                sql,
                new MapSqlParameterSource("email", email),
                this::mapRow
        );
        if (users.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(users.get(0));
    }

    public AuthUserEntity create(
            String username,
            String passwordHash,
            String nickname,
            String email,
            String role,
            String status
    ) {
        String sql = """
                INSERT INTO blog_user
                (username, password_hash, nickname, email, role, status, created_at, updated_at)
                VALUES
                (:username, :passwordHash, :nickname, :email, :role, :status, :createdAt, :updatedAt)
                """;
        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("username", username)
                .addValue("passwordHash", passwordHash)
                .addValue("nickname", nickname)
                .addValue("email", email)
                .addValue("role", role)
                .addValue("status", status)
                .addValue("createdAt", now)
                .addValue("updatedAt", now);

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to generate user id.");
        }
        return findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("User creation failed."));
    }

    public long countUsers() {
        String sql = "SELECT COUNT(1) FROM blog_user";
        Long total = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource(), Long.class);
        return total == null ? 0L : total;
    }

    public Optional<AuthUserEntity> findById(Long id) {
        String sql = """
                SELECT id, username, password_hash, nickname, email, role, status, created_at, updated_at
                FROM blog_user
                WHERE id = :id
                LIMIT 1
                """;
        List<AuthUserEntity> users = jdbcTemplate.query(sql, new MapSqlParameterSource("id", id), this::mapRow);
        if (users.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(users.get(0));
    }

    public List<AuthUserEntity> findUsers(String keyword, String role, String status) {
        String normalizedKeyword = keyword == null ? null : keyword.trim().toLowerCase(Locale.ROOT);
        String normalizedRole = role == null ? null : role.trim().toUpperCase(Locale.ROOT);
        String normalizedStatus = status == null ? null : status.trim().toUpperCase(Locale.ROOT);

        String sql = """
                SELECT id, username, password_hash, nickname, email, role, status, created_at, updated_at
                FROM blog_user
                WHERE (:keyword IS NULL
                       OR LOWER(username) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(nickname, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(email, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:role IS NULL OR role = :role)
                  AND (:status IS NULL OR status = :status)
                ORDER BY id DESC
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("keyword", normalizedKeyword == null || normalizedKeyword.isBlank() ? null : normalizedKeyword)
                .addValue("role", normalizedRole == null || normalizedRole.isBlank() ? null : normalizedRole)
                .addValue("status", normalizedStatus == null || normalizedStatus.isBlank() ? null : normalizedStatus);
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public List<AuthUserEntity> findUsersPage(String keyword, String role, String status, int offset, int size) {
        String sql = """
                SELECT id, username, password_hash, nickname, email, role, status, created_at, updated_at
                FROM blog_user
                WHERE (:keyword IS NULL
                       OR LOWER(username) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(nickname, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(email, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:role IS NULL OR role = :role)
                  AND (:status IS NULL OR status = :status)
                ORDER BY id DESC
                LIMIT :size OFFSET :offset
                """;
        return jdbcTemplate.query(sql, buildUserFilterParams(keyword, role, status)
                .addValue("size", size)
                .addValue("offset", offset), this::mapRow);
    }

    public long countUsers(String keyword, String role, String status) {
        String sql = """
                SELECT COUNT(1)
                FROM blog_user
                WHERE (:keyword IS NULL
                       OR LOWER(username) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(nickname, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(email, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:role IS NULL OR role = :role)
                  AND (:status IS NULL OR status = :status)
                """;
        Long total = jdbcTemplate.queryForObject(sql, buildUserFilterParams(keyword, role, status), Long.class);
        return total == null ? 0L : total;
    }

    private MapSqlParameterSource buildUserFilterParams(String keyword, String role, String status) {
        String normalizedKeyword = keyword == null ? null : keyword.trim().toLowerCase(Locale.ROOT);
        String normalizedRole = role == null ? null : role.trim().toUpperCase(Locale.ROOT);
        String normalizedStatus = status == null ? null : status.trim().toUpperCase(Locale.ROOT);
        return new MapSqlParameterSource()
                .addValue("keyword", normalizedKeyword == null || normalizedKeyword.isBlank() ? null : normalizedKeyword)
                .addValue("role", normalizedRole == null || normalizedRole.isBlank() ? null : normalizedRole)
                .addValue("status", normalizedStatus == null || normalizedStatus.isBlank() ? null : normalizedStatus);
    }

    public boolean updateRole(Long id, String role) {
        String sql = """
                UPDATE blog_user
                SET role = :role, updated_at = :updatedAt
                WHERE id = :id
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("role", role)
                .addValue("updatedAt", LocalDateTime.now());
        return jdbcTemplate.update(sql, params) > 0;
    }

    public boolean updateStatus(Long id, String status) {
        String sql = """
                UPDATE blog_user
                SET status = :status, updated_at = :updatedAt
                WHERE id = :id
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("status", status)
                .addValue("updatedAt", LocalDateTime.now());
        return jdbcTemplate.update(sql, params) > 0;
    }

    public boolean updateProfile(Long id, String nickname, String email) {
        String sql = """
                UPDATE blog_user
                SET nickname = :nickname,
                    email = :email,
                    updated_at = :updatedAt
                WHERE id = :id
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("nickname", nickname)
                .addValue("email", email)
                .addValue("updatedAt", LocalDateTime.now());
        return jdbcTemplate.update(sql, params) > 0;
    }

    public boolean updatePassword(Long id, String passwordHash) {
        String sql = """
                UPDATE blog_user
                SET password_hash = :passwordHash,
                    updated_at = :updatedAt
                WHERE id = :id
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("passwordHash", passwordHash)
                .addValue("updatedAt", LocalDateTime.now());
        return jdbcTemplate.update(sql, params) > 0;
    }

    public long countUsersByRole(String role) {
        String sql = "SELECT COUNT(1) FROM blog_user WHERE role = :role";
        Long total = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource("role", role), Long.class);
        return total == null ? 0L : total;
    }

    private AuthUserEntity mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new AuthUserEntity(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("nickname"),
                rs.getString("email"),
                rs.getString("role"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
