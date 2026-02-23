package com.xiaomay.blog.comment.repository;

import com.xiaomay.blog.comment.domain.Comment;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public class CommentRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public CommentRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Comment create(Comment comment) {
        String sql = """
                INSERT INTO comment
                (article_id, parent_id, user_id, username, content, status, created_at, updated_at)
                VALUES
                (:articleId, :parentId, :userId, :username, :content, :status, :createdAt, :updatedAt)
                """;

        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("articleId", comment.articleId())
                .addValue("parentId", comment.parentId())
                .addValue("userId", comment.userId())
                .addValue("username", comment.username())
                .addValue("content", comment.content())
                .addValue("status", comment.status())
                .addValue("createdAt", now)
                .addValue("updatedAt", now);

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to generate comment id.");
        }
        return findById(key.longValue())
                .orElseThrow(() -> new IllegalStateException("Comment create failed."));
    }

    public Optional<Comment> findById(Long id) {
        String sql = """
                SELECT id, article_id, parent_id, user_id, username, content, status, created_at, updated_at
                FROM comment
                WHERE id = :id
                """;

        List<Comment> list = jdbcTemplate.query(sql, new MapSqlParameterSource("id", id), this::mapRow);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<Comment> find(Long articleId, Long userId, String status) {
        String sql = """
                SELECT id, article_id, parent_id, user_id, username, content, status, created_at, updated_at
                FROM comment
                WHERE (:articleId IS NULL OR article_id = :articleId)
                  AND (:userId IS NULL OR user_id = :userId)
                  AND (:status IS NULL OR status = :status)
                ORDER BY created_at DESC, id DESC
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("articleId", articleId)
                .addValue("userId", userId)
                .addValue("status", status);

        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public List<Comment> findPage(
            Long articleId,
            Long userId,
            String status,
            String keyword,
            String articleTitleKeyword,
            int offset,
            int size
    ) {
        String sql = """
                SELECT c.id, c.article_id, c.parent_id, c.user_id, c.username, c.content, c.status, c.created_at, c.updated_at
                FROM comment c
                LEFT JOIN article a ON a.id = c.article_id
                WHERE (:articleId IS NULL OR c.article_id = :articleId)
                  AND (:userId IS NULL OR c.user_id = :userId)
                  AND (:status IS NULL OR c.status = :status)
                  AND (
                    :keyword IS NULL
                    OR c.content LIKE CONCAT('%', :keyword, '%')
                    OR CAST(c.article_id AS CHAR) LIKE CONCAT('%', :keyword, '%')
                  )
                  AND (:articleTitleKeyword IS NULL OR a.title LIKE CONCAT('%', :articleTitleKeyword, '%'))
                ORDER BY c.created_at DESC, c.id DESC
                LIMIT :size OFFSET :offset
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("articleId", articleId)
                .addValue("userId", userId)
                .addValue("status", status)
                .addValue("keyword", keyword)
                .addValue("articleTitleKeyword", articleTitleKeyword)
                .addValue("size", size)
                .addValue("offset", offset);

        return jdbcTemplate.query(sql, params, this::mapRow);
    }

    public long count(Long articleId, Long userId, String status, String keyword, String articleTitleKeyword) {
        String sql = """
                SELECT COUNT(1)
                FROM comment c
                LEFT JOIN article a ON a.id = c.article_id
                WHERE (:articleId IS NULL OR c.article_id = :articleId)
                  AND (:userId IS NULL OR c.user_id = :userId)
                  AND (:status IS NULL OR c.status = :status)
                  AND (
                    :keyword IS NULL
                    OR c.content LIKE CONCAT('%', :keyword, '%')
                    OR CAST(c.article_id AS CHAR) LIKE CONCAT('%', :keyword, '%')
                  )
                  AND (:articleTitleKeyword IS NULL OR a.title LIKE CONCAT('%', :articleTitleKeyword, '%'))
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("articleId", articleId)
                .addValue("userId", userId)
                .addValue("status", status)
                .addValue("keyword", keyword)
                .addValue("articleTitleKeyword", articleTitleKeyword);
        Long total = jdbcTemplate.queryForObject(sql, params, Long.class);
        return total == null ? 0L : total;
    }

    public boolean updateStatus(Long id, String status) {
        String sql = """
                UPDATE comment
                SET status = :status,
                    updated_at = :updatedAt
                WHERE id = :id
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("status", status)
                .addValue("updatedAt", LocalDateTime.now());

        return jdbcTemplate.update(sql, params) > 0;
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM comment WHERE id = :id";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("id", id)) > 0;
    }

    public int deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        String sql = "DELETE FROM comment WHERE id IN (:ids)";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("ids", ids));
    }

    private Comment mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new Comment(
                rs.getLong("id"),
                rs.getLong("article_id"),
                rs.getObject("parent_id", Long.class),
                rs.getLong("user_id"),
                rs.getString("username"),
                rs.getString("content"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
