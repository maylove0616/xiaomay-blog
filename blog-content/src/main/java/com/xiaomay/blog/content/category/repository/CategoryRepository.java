package com.xiaomay.blog.content.category.repository;

import com.xiaomay.blog.content.category.domain.Category;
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
public class CategoryRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public CategoryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Category create(Category category) {
        String sql = """
                INSERT INTO category (name, description, sort, status, created_at, updated_at)
                VALUES (:name, :description, :sort, :status, :createdAt, :updatedAt)
                """;

        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("name", category.name())
                .addValue("description", category.description())
                .addValue("sort", category.sort())
                .addValue("status", category.status())
                .addValue("createdAt", now)
                .addValue("updatedAt", now);

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to generate category id.");
        }
        return findById(key.longValue())
                .orElseThrow(() -> new IllegalStateException("Category create failed."));
    }

    public Optional<Category> findById(Long id) {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM category
                WHERE id = :id
                """;

        List<Category> list = jdbcTemplate.query(sql, new MapSqlParameterSource("id", id), this::mapRow);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public Optional<Category> findByName(String name) {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM category
                WHERE name = :name
                LIMIT 1
                """;

        List<Category> list = jdbcTemplate.query(sql, new MapSqlParameterSource("name", name), this::mapRow);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<Category> findAll() {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM category
                ORDER BY sort ASC, id DESC
                """;
        return jdbcTemplate.query(sql, new MapSqlParameterSource(), this::mapRow);
    }

    public List<Category> findPage(int offset, int size, String keyword, String status) {
        String sql = """
                SELECT id, name, description, sort, status, created_at, updated_at
                FROM category
                WHERE (:keyword IS NULL
                       OR LOWER(name) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(description, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:status IS NULL OR status = :status)
                ORDER BY sort ASC, id DESC
                LIMIT :size OFFSET :offset
                """;
        MapSqlParameterSource params = buildFilterParams(keyword, status)
                .addValue("size", size)
                .addValue("offset", offset);
        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public long count(String keyword, String status) {
        String sql = """
                SELECT COUNT(1)
                FROM category
                WHERE (:keyword IS NULL
                       OR LOWER(name) LIKE CONCAT('%', :keyword, '%')
                       OR LOWER(COALESCE(description, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (:status IS NULL OR status = :status)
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

    public boolean update(Category category) {
        String sql = """
                UPDATE category
                SET name = :name,
                    description = :description,
                    sort = :sort,
                    status = :status,
                    updated_at = :updatedAt
                WHERE id = :id
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", category.id())
                .addValue("name", category.name())
                .addValue("description", category.description())
                .addValue("sort", category.sort())
                .addValue("status", category.status())
                .addValue("updatedAt", LocalDateTime.now());

        return jdbcTemplate.update(sql, params) > 0;
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM category WHERE id = :id";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("id", id)) > 0;
    }

    public long countArticlesByCategoryId(Long categoryId) {
        String sql = "SELECT COUNT(1) FROM article WHERE category_id = :categoryId";
        Long count = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource("categoryId", categoryId), Long.class);
        return count == null ? 0L : count;
    }

    private Category mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Category(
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
