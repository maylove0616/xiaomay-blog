package com.xiaomay.blog.content.article.repository;

import com.xiaomay.blog.content.article.domain.Article;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Repository
public class ArticleRepository {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public ArticleRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Article create(Article article) {
        String sql = """
                INSERT INTO article
                (title, slug, cover_image_url, summary, content, status, author_id, category_id, publish_time, created_at, updated_at)
                VALUES
                (:title, :slug, :coverImageUrl, :summary, :content, :status, :authorId, :categoryId, :publishTime, :createdAt, :updatedAt)
                """;

        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("title", article.title())
                .addValue("slug", article.slug())
                .addValue("coverImageUrl", article.coverImageUrl())
                .addValue("summary", article.summary())
                .addValue("content", article.content())
                .addValue("status", article.status())
                .addValue("authorId", article.authorId())
                .addValue("categoryId", article.categoryId())
                .addValue("publishTime", article.publishTime())
                .addValue("createdAt", now)
                .addValue("updatedAt", now);

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(sql, params, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("Failed to get id after creating article.");
        }
        return findById(key.longValue())
                .orElseThrow(() -> new IllegalStateException("Created article not found."));
    }

    public void setArticleTags(Long articleId, List<Long> tagIds) {
        jdbcTemplate.update("DELETE FROM article_tag WHERE article_id = :articleId", new MapSqlParameterSource("articleId", articleId));
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }

        String insertSql = "INSERT INTO article_tag (article_id, tag_id) VALUES (:articleId, :tagId)";
        List<SqlParameterSource> batch = new ArrayList<>();
        for (Long tagId : tagIds) {
            batch.add(new MapSqlParameterSource().addValue("articleId", articleId).addValue("tagId", tagId));
        }
        jdbcTemplate.batchUpdate(insertSql, batch.toArray(new SqlParameterSource[0]));
    }

    public Optional<Article> findById(Long id) {
        String sql = """
                SELECT a.id, a.title, a.slug, a.cover_image_url, a.summary, a.content, a.status, a.author_id,
                       u.username AS author_name, a.category_id, c.name AS category_name, a.publish_time, a.created_at, a.updated_at
                FROM article a
                LEFT JOIN blog_user u ON a.author_id = u.id
                LEFT JOIN category c ON a.category_id = c.id
                WHERE a.id = :id
                """;

        List<Article> results = jdbcTemplate.query(sql, new MapSqlParameterSource("id", id), articleRowMapper());
        if (results.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(loadTags(results.get(0)));
    }

    public Optional<Article> findBySlug(String slug) {
        String sql = """
                SELECT a.id, a.title, a.slug, a.cover_image_url, a.summary, a.content, a.status, a.author_id,
                       u.username AS author_name, a.category_id, c.name AS category_name, a.publish_time, a.created_at, a.updated_at
                FROM article a
                LEFT JOIN blog_user u ON a.author_id = u.id
                LEFT JOIN category c ON a.category_id = c.id
                WHERE a.slug = :slug
                LIMIT 1
                """;

        List<Article> results = jdbcTemplate.query(sql, new MapSqlParameterSource("slug", slug), articleRowMapper());
        if (results.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(loadTags(results.get(0)));
    }

    public boolean existsBySlug(String slug, Long excludeId) {
        String sql = """
                SELECT COUNT(1)
                FROM article
                WHERE slug = :slug
                  AND (:excludeId IS NULL OR id <> :excludeId)
                """;
        Long count = jdbcTemplate.queryForObject(sql,
                new MapSqlParameterSource().addValue("slug", slug).addValue("excludeId", excludeId),
                Long.class);
        return count != null && count > 0;
    }

    public boolean update(Article article) {
        String sql = """
                UPDATE article
                SET title = :title,
                    slug = :slug,
                    cover_image_url = :coverImageUrl,
                    summary = :summary,
                    content = :content,
                    status = :status,
                    category_id = :categoryId,
                    publish_time = :publishTime,
                    updated_at = :updatedAt
                WHERE id = :id
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", article.id())
                .addValue("title", article.title())
                .addValue("slug", article.slug())
                .addValue("coverImageUrl", article.coverImageUrl())
                .addValue("summary", article.summary())
                .addValue("content", article.content())
                .addValue("status", article.status())
                .addValue("categoryId", article.categoryId())
                .addValue("publishTime", article.publishTime())
                .addValue("updatedAt", LocalDateTime.now());

        int updatedRows = jdbcTemplate.update(sql, params);
        return updatedRows > 0;
    }

    public int updateSlug(Long articleId, String slug) {
        String sql = """
                UPDATE article
                SET slug = :slug,
                    updated_at = :updatedAt
                WHERE id = :id
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", articleId)
                .addValue("slug", slug)
                .addValue("updatedAt", LocalDateTime.now());
        return jdbcTemplate.update(sql, params);
    }

    public boolean deleteById(Long id) {
        jdbcTemplate.update("DELETE FROM article_tag WHERE article_id = :id", new MapSqlParameterSource("id", id));
        String sql = "DELETE FROM article WHERE id = :id";
        int deletedRows = jdbcTemplate.update(sql, new MapSqlParameterSource("id", id));
        return deletedRows > 0;
    }

    public List<Article> findPage(
            int offset,
            int size,
            Long categoryId,
            Long tagId,
            Long authorId,
            String status,
            String keyword
    ) {
        String sql = """
                SELECT a.id, a.title, a.slug, a.cover_image_url, a.summary, a.content, a.status, a.author_id,
                       u.username AS author_name, a.category_id, c.name AS category_name, a.publish_time, a.created_at, a.updated_at
                FROM article a
                LEFT JOIN blog_user u ON a.author_id = u.id
                LEFT JOIN category c ON a.category_id = c.id
                WHERE (:categoryId IS NULL OR a.category_id = :categoryId)
                  AND (:authorId IS NULL OR a.author_id = :authorId)
                  AND (:status IS NULL OR a.status = :status)
                  AND (:keyword IS NULL OR LOWER(a.title) LIKE CONCAT('%', :keyword, '%') OR LOWER(COALESCE(a.summary, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (
                    :tagId IS NULL OR EXISTS (
                      SELECT 1 FROM article_tag at WHERE at.article_id = a.id AND at.tag_id = :tagId
                    )
                  )
                ORDER BY a.id DESC
                LIMIT :size OFFSET :offset
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("offset", offset)
                .addValue("size", size)
                .addValue("categoryId", categoryId)
                .addValue("authorId", authorId)
                .addValue("status", status)
                .addValue("keyword", keyword)
                .addValue("tagId", tagId);

        List<Article> list = jdbcTemplate.query(sql, params, articleRowMapper());
        return list.stream().map(this::loadTags).toList();
    }

    public long count(Long categoryId, Long tagId, Long authorId, String status, String keyword) {
        String sql = """
                SELECT COUNT(1)
                FROM article a
                WHERE (:categoryId IS NULL OR a.category_id = :categoryId)
                  AND (:authorId IS NULL OR a.author_id = :authorId)
                  AND (:status IS NULL OR a.status = :status)
                  AND (:keyword IS NULL OR LOWER(a.title) LIKE CONCAT('%', :keyword, '%') OR LOWER(COALESCE(a.summary, '')) LIKE CONCAT('%', :keyword, '%'))
                  AND (
                    :tagId IS NULL OR EXISTS (
                      SELECT 1 FROM article_tag at WHERE at.article_id = a.id AND at.tag_id = :tagId
                    )
                  )
                """;
        Long total = jdbcTemplate.queryForObject(sql,
                new MapSqlParameterSource()
                        .addValue("categoryId", categoryId)
                        .addValue("tagId", tagId)
                        .addValue("authorId", authorId)
                        .addValue("status", status)
                        .addValue("keyword", keyword),
                Long.class);
        return total == null ? 0L : total;
    }

    public long countTodayCreated() {
        String sql = "SELECT COUNT(1) FROM article WHERE DATE(created_at) = CURDATE()";
        Long total = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource(), Long.class);
        return total == null ? 0L : total;
    }

    public List<Article> findAllWithoutSlug() {
        String sql = """
                SELECT a.id, a.title, a.slug, a.cover_image_url, a.summary, a.content, a.status, a.author_id,
                       u.username AS author_name, a.category_id, c.name AS category_name, a.publish_time, a.created_at, a.updated_at
                FROM article a
                LEFT JOIN blog_user u ON a.author_id = u.id
                LEFT JOIN category c ON a.category_id = c.id
                WHERE a.slug IS NULL OR TRIM(a.slug) = ''
                ORDER BY a.id ASC
                """;
        return jdbcTemplate.query(sql, new MapSqlParameterSource(), articleRowMapper());
    }

    public boolean hasSlugColumn() {
        String sql = """
                SELECT COUNT(1)
                FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'article'
                  AND COLUMN_NAME = 'slug'
                """;
        Long count = jdbcTemplate.queryForObject(sql, new MapSqlParameterSource(), Long.class);
        return count != null && count > 0;
    }

    private RowMapper<Article> articleRowMapper() {
        return this::mapArticle;
    }

    private Article mapArticle(ResultSet rs, int rowNum) throws SQLException {
        return new Article(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("slug"),
                rs.getString("cover_image_url"),
                rs.getString("summary"),
                rs.getString("content"),
                rs.getString("status"),
                rs.getLong("author_id"),
                rs.getString("author_name"),
                rs.getObject("category_id", Long.class),
                rs.getString("category_name"),
                Collections.emptyList(),
                Collections.emptyList(),
                rs.getTimestamp("publish_time") == null ? null : rs.getTimestamp("publish_time").toLocalDateTime(),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }

    private Article loadTags(Article article) {
        List<Long> tagIds = findTagIdsByArticleId(article.id());
        List<String> tagNames = findTagNamesByArticleId(article.id());
        return new Article(
                article.id(),
                article.title(),
                article.slug(),
                article.coverImageUrl(),
                article.summary(),
                article.content(),
                article.status(),
                article.authorId(),
                article.authorName(),
                article.categoryId(),
                article.categoryName(),
                tagIds,
                tagNames,
                article.publishTime(),
                article.createdAt(),
                article.updatedAt()
        );
    }

    private List<Long> findTagIdsByArticleId(Long articleId) {
        String sql = "SELECT tag_id FROM article_tag WHERE article_id = :articleId ORDER BY tag_id ASC";
        List<Long> ids = jdbcTemplate.queryForList(sql, new MapSqlParameterSource("articleId", articleId), Long.class);
        return ids == null ? List.of() : ids;
    }

    private List<String> findTagNamesByArticleId(Long articleId) {
        String sql = """
                SELECT t.name
                FROM article_tag at
                JOIN tag t ON at.tag_id = t.id
                WHERE at.article_id = :articleId
                ORDER BY t.sort ASC, t.id ASC
                """;
        return jdbcTemplate.queryForList(sql, new MapSqlParameterSource("articleId", articleId), String.class);
    }
}
