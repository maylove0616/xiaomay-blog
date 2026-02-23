package com.xiaomay.blog.auth.repository;

import com.xiaomay.blog.auth.model.AuditLog;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Repository
public class AuditLogRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public AuditLogRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void create(
            Long operatorId,
            String operatorUsername,
            String operatorRole,
            String action,
            String targetType,
            String targetId,
            String detail
    ) {
        String sql = """
                INSERT INTO audit_log
                (operator_id, operator_username, operator_role, action, target_type, target_id, detail, created_at)
                VALUES
                (:operatorId, :operatorUsername, :operatorRole, :action, :targetType, :targetId, :detail, :createdAt)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("operatorId", operatorId)
                .addValue("operatorUsername", normalizeNullable(operatorUsername))
                .addValue("operatorRole", normalizeNullable(operatorRole))
                .addValue("action", action)
                .addValue("targetType", normalizeNullable(targetType))
                .addValue("targetId", normalizeNullable(targetId))
                .addValue("detail", truncateDetail(detail))
                .addValue("createdAt", LocalDateTime.now());
        jdbcTemplate.update(sql, params);
    }

    public List<AuditLog> findPage(
            String keyword,
            String action,
            LocalDate startDate,
            LocalDate endDate,
            int offset,
            int size
    ) {
        String normalizedKeyword = normalizeKeyword(keyword);
        String normalizedAction = normalizeAction(action);
        String sql = """
                SELECT id, operator_id, operator_username, operator_role, action, target_type, target_id, detail, created_at
                FROM audit_log
                WHERE (:keyword IS NULL
                       OR LOWER(COALESCE(operator_username, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(action, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(target_type, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(target_id, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(detail, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:action IS NULL OR action = :action)
                  AND (:startTime IS NULL OR created_at >= :startTime)
                  AND (:endTime IS NULL OR created_at < :endTime)
                ORDER BY created_at DESC, id DESC
                LIMIT :size OFFSET :offset
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("keyword", normalizedKeyword)
                .addValue("action", normalizedAction)
                .addValue("startTime", toStartTime(startDate))
                .addValue("endTime", toEndTimeExclusive(endDate))
                .addValue("size", size)
                .addValue("offset", offset);
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public long count(String keyword, String action, LocalDate startDate, LocalDate endDate) {
        String normalizedKeyword = normalizeKeyword(keyword);
        String normalizedAction = normalizeAction(action);
        String sql = """
                SELECT COUNT(1)
                FROM audit_log
                WHERE (:keyword IS NULL
                       OR LOWER(COALESCE(operator_username, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(action, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(target_type, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(target_id, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(detail, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:action IS NULL OR action = :action)
                  AND (:startTime IS NULL OR created_at >= :startTime)
                  AND (:endTime IS NULL OR created_at < :endTime)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("keyword", normalizedKeyword)
                .addValue("action", normalizedAction)
                .addValue("startTime", toStartTime(startDate))
                .addValue("endTime", toEndTimeExclusive(endDate));
        Long total = jdbcTemplate.queryForObject(sql, params, Long.class);
        return total == null ? 0L : total;
    }

    public List<AuditLog> findForExport(
            String keyword,
            String action,
            LocalDate startDate,
            LocalDate endDate,
            int limit
    ) {
        String normalizedKeyword = normalizeKeyword(keyword);
        String normalizedAction = normalizeAction(action);
        String sql = """
                SELECT id, operator_id, operator_username, operator_role, action, target_type, target_id, detail, created_at
                FROM audit_log
                WHERE (:keyword IS NULL
                       OR LOWER(COALESCE(operator_username, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(action, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(target_type, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(target_id, '')) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(detail, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:action IS NULL OR action = :action)
                  AND (:startTime IS NULL OR created_at >= :startTime)
                  AND (:endTime IS NULL OR created_at < :endTime)
                ORDER BY created_at DESC, id DESC
                LIMIT :limit
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("keyword", normalizedKeyword)
                .addValue("action", normalizedAction)
                .addValue("startTime", toStartTime(startDate))
                .addValue("endTime", toEndTimeExclusive(endDate))
                .addValue("limit", limit);
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeAction(String action) {
        if (action == null || action.isBlank()) {
            return null;
        }
        return action.trim().toUpperCase(Locale.ROOT);
    }

    private Timestamp toStartTime(LocalDate startDate) {
        if (startDate == null) {
            return null;
        }
        return Timestamp.valueOf(startDate.atStartOfDay());
    }

    private Timestamp toEndTimeExclusive(LocalDate endDate) {
        if (endDate == null) {
            return null;
        }
        return Timestamp.valueOf(endDate.plusDays(1).atStartOfDay());
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String truncateDetail(String detail) {
        String normalized = normalizeNullable(detail);
        if (normalized == null) {
            return null;
        }
        if (normalized.length() <= 500) {
            return normalized;
        }
        return normalized.substring(0, 500);
    }

    private AuditLog mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new AuditLog(
                rs.getLong("id"),
                rs.getObject("operator_id", Long.class),
                rs.getString("operator_username"),
                rs.getString("operator_role"),
                rs.getString("action"),
                rs.getString("target_type"),
                rs.getString("target_id"),
                rs.getString("detail"),
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }
}
