package com.xiaomay.blog.content.file.repository;

import com.xiaomay.blog.content.file.domain.FileObject;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class FileObjectRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public FileObjectRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public FileObject create(FileObject fileObject) {
        String sql = """
                INSERT INTO file_object
                (biz_type, origin_name, object_key, size, content_type, url, uploader_id, created_at)
                VALUES
                (:bizType, :originName, :objectKey, :size, :contentType, :url, :uploaderId, :createdAt)
                """;

        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("bizType", fileObject.bizType())
                .addValue("originName", fileObject.originName())
                .addValue("objectKey", fileObject.objectKey())
                .addValue("size", fileObject.size())
                .addValue("contentType", fileObject.contentType())
                .addValue("url", fileObject.url())
                .addValue("uploaderId", fileObject.uploaderId())
                .addValue("createdAt", now);

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder);
        Number key = keyHolder.getKey();
        return new FileObject(
                key == null ? null : key.longValue(),
                fileObject.bizType(),
                fileObject.originName(),
                fileObject.objectKey(),
                fileObject.size(),
                fileObject.contentType(),
                fileObject.url(),
                fileObject.uploaderId(),
                now
        );
    }

    public List<FileObject> findPage(int offset, int size, String bizType, String keyword, LocalDate startDate, LocalDate endDate) {
        String sql = """
                SELECT id, biz_type, origin_name, object_key, size, content_type, url, uploader_id, created_at
                FROM file_object
                WHERE (:bizType IS NULL OR biz_type = :bizType)
                  AND (:keyword IS NULL OR origin_name LIKE CONCAT('%', :keyword, '%') OR object_key LIKE CONCAT('%', :keyword, '%'))
                  AND (:startTime IS NULL OR created_at >= :startTime)
                  AND (:endTime IS NULL OR created_at < :endTime)
                ORDER BY id DESC
                LIMIT :size OFFSET :offset
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("offset", offset)
                .addValue("size", size)
                .addValue("bizType", normalize(bizType))
                .addValue("keyword", normalize(keyword))
                .addValue("startTime", startDate == null ? null : Timestamp.valueOf(startDate.atStartOfDay()))
                .addValue("endTime", endDate == null ? null : Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public long count(String bizType, String keyword, LocalDate startDate, LocalDate endDate) {
        String sql = """
                SELECT COUNT(1)
                FROM file_object
                WHERE (:bizType IS NULL OR biz_type = :bizType)
                  AND (:keyword IS NULL OR origin_name LIKE CONCAT('%', :keyword, '%') OR object_key LIKE CONCAT('%', :keyword, '%'))
                  AND (:startTime IS NULL OR created_at >= :startTime)
                  AND (:endTime IS NULL OR created_at < :endTime)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("bizType", normalize(bizType))
                .addValue("keyword", normalize(keyword))
                .addValue("startTime", startDate == null ? null : Timestamp.valueOf(startDate.atStartOfDay()))
                .addValue("endTime", endDate == null ? null : Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
        Long total = jdbcTemplate.queryForObject(sql, params, Long.class);
        return total == null ? 0L : total;
    }

    public Optional<FileObject> findById(Long id) {
        String sql = """
                SELECT id, biz_type, origin_name, object_key, size, content_type, url, uploader_id, created_at
                FROM file_object
                WHERE id = :id
                LIMIT 1
                """;
        List<FileObject> list = jdbcTemplate.query(sql, new MapSqlParameterSource("id", id), this::mapRow);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM file_object WHERE id = :id";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("id", id)) > 0;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private FileObject mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new FileObject(
                rs.getLong("id"),
                rs.getString("biz_type"),
                rs.getString("origin_name"),
                rs.getString("object_key"),
                rs.getLong("size"),
                rs.getString("content_type"),
                rs.getString("url"),
                rs.getObject("uploader_id", Long.class),
                createdAt == null ? null : createdAt.toLocalDateTime()
        );
    }
}
