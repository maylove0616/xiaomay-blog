package com.xiaomay.blog.content.tag.repository;

import com.xiaomay.blog.content.tag.domain.Tag;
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
public class TagRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public TagRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Tag create(Tag tag) {
        String sql = """
                INSERT INTO tag (name, description, sort, status, created_at, updated_at)
                VALUES (:name, :description, :sort, :status, :createdAt, :updatedAt)
                """;

        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("name", tag.name())
                .addValue("description", tag.description())
                .addValue("sort", tag.sort())
                .addValue("status", tag.status())
                .addValue("createdAt", now)
                .addValue("updatedAt", now);

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to generate tag id.");
        }
        return findById(key.longValue())
                .orElseThrow(() -> new IllegalStateException("Tag create failed."));
    }

    public Optional<Tag> findById(Long id) {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM tag
                WHERE id = :id
                """;
        List<Tag> list = jdbcTemplate.query(sql, new MapSqlParameterSource("id", id), this::mapRow);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<Tag> findByName(String name) {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM tag
                WHERE name = :name
                LIMIT 1
                """;
        List<Tag> list = jdbcTemplate.query(sql, new MapSqlParameterSource("name", name), this::mapRow);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<Tag> findAll() {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM tag
                ORDER BY sort ASC, id DESC
                """;
        return jdbcTemplate.query(sql, new MapSqlParameterSource(), this::mapRow);
    }

    public List<Tag> findPage(int offset, int size, String sortMode, String keyword, String status) {
        String orderBy = switch (sortMode == null ? "default" : sortMode) {
            case "articleDesc" -> "articleCount DESC, t.sort ASC, t.id DESC";
            case "articleAsc" -> "articleCount ASC, t.sort ASC, t.id DESC";
            default -> "t.sort ASC, t.id DESC";
        };
        String sql = """
                SELECT t.id, t.name, t.description, t.sort, t.status, t.created_at, t.updated_at,
                       (SELECT COUNT(1) FROM article_tag at WHERE at.tag_id = t.id) AS articleCount
                FROM tag t
                WHERE (:keyword IS NULL
                       OR LOWER(t.name) LIKE CONCAT('%%', :keyword, '%%')
                       OR LOWER(COALESCE(t.description, '')) LIKE CONCAT('%%', :keyword, '%%'))
                  AND (:status IS NULL OR t.status = :status)
                ORDER BY %s
                LIMIT :size OFFSET :offset
                """.formatted(orderBy);
        MapSqlParameterSource params = buildFilterParams(keyword, status)
                .addValue("size", size)
                .addValue("offset", offset);
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public long count(String keyword, String status) {
        String sql = """
                SELECT COUNT(1)
                FROM tag t
                WHERE (:keyword IS NULL
                       OR LOWER(t.name) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(t.description, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:status IS NULL OR t.status = :status)
                """;
        Long total = jdbcTemplate.queryForObject(sql, buildFilterParams(keyword, status), Long.class);
        return total == null ? 0L : total;
    }

    private MapSqlParameterSource buildFilterParams(String keyword, String status) {
        String normalizedKeyword = keyword == null ? null : keyword.trim().toLowerCase(Locale.ROOT);
        String normalizedStatus = status == null ? null : status.trim().toUpperCase(Locale.ROOT);
        return new MapSqlParameterSource()
                .addValue("keyword", normalizedKeyword == null || normalizedKeyword.isBlank() ? null : normalizedKeyword)
                .addValue("status", normalizedStatus == null || normalizedStatus.isBlank() ? null : normalizedStatus);
    }

    public boolean update(Tag tag) {
        String sql = """
                UPDATE tag
                SET name = :name,
                    description = :description,
                    sort = :sort,
                    status = :status,
                    updated_at = :updatedAt
                WHERE id = :id
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", tag.id())
                .addValue("name", tag.name())
                .addValue("description", tag.description())
                .addValue("sort", tag.sort())
                .addValue("status", tag.status())
                .addValue("updatedAt", LocalDateTime.now());

        return jdbcTemplate.update(sql, params) > 0;
    }

    public boolean deleteById(Long id) {
        jdbcTemplate.update("DELETE FROM article_tag WHERE tag_id = :id", new MapSqlParameterSource("id", id));
        String sql = "DELETE FROM tag WHERE id = :id";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("id", id)) > 0;
    }

    public int deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        jdbcTemplate.update("DELETE FROM article_tag WHERE tag_id IN (:ids)", new MapSqlParameterSource("ids", ids));
        String sql = "DELETE FROM tag WHERE id IN (:ids)";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("ids", ids));
    }

    public int mergeTagToTarget(Long sourceTagId, Long targetTagId) {
        String insertSql = """
                INSERT IGNORE INTO article_tag (article_id, tag_id)
                SELECT article_id, :targetTagId
                FROM article_tag
                WHERE tag_id = :sourceTagId
                """;
        int inserted = jdbcTemplate.update(insertSql,
                new MapSqlParameterSource().addValue("sourceTagId", sourceTagId).addValue("targetTagId", targetTagId));
        jdbcTemplate.update("DELETE FROM article_tag WHERE tag_id = :sourceTagId", new MapSqlParameterSource("sourceTagId", sourceTagId));
        return inserted;
    }

    public long countArticlesByTagId(Long tagId) {
        String sql = "SELECT COUNT(1) FROM article_tag WHERE tag_id = :tagId";
        Long count = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource("tagId", tagId), Long.class);
        return count == null ? 0L : count;
    }

    private Tag mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Tag(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getInt("sort"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
