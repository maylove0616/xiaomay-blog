package com.xiaomay.blog.content.settings.repository;

import com.xiaomay.blog.content.settings.domain.SiteSettingsEntity;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class SiteSettingsRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SiteSettingsRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<SiteSettingsEntity> findAll() {
        String sql = """
                SELECT setting_key, setting_value, updated_by, updated_at
                FROM site_setting
                """;
        return jdbcTemplate.query(sql, new MapSqlParameterSource(), this::mapRow);
    }

    public void upsert(String key, String value, Long operatorId) {
        String sql = """
                INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
                VALUES(:settingKey, :settingValue, :updatedBy, :updatedAt)
                ON DUPLICATE KEY UPDATE
                    setting_value = VALUES(setting_value),
                    updated_by = VALUES(updated_by),
                    updated_at = VALUES(updated_at)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("settingKey", key)
                .addValue("settingValue", value)
                .addValue("updatedBy", operatorId)
                .addValue("updatedAt", LocalDateTime.now());
        jdbcTemplate.update(sql, params);
    }

    private SiteSettingsEntity mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new SiteSettingsEntity(
                rs.getString("setting_key"),
                rs.getString("setting_value"),
                rs.getObject("updated_by") == null ? null : rs.getLong("updated_by"),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
