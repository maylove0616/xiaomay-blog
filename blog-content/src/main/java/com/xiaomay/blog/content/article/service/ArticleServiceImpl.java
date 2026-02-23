package com.xiaomay.blog.content.article.service;

import com.xiaomay.blog.content.article.api.dto.ArticleResponse;
import com.xiaomay.blog.content.article.api.dto.ArticleStatsResponse;
import com.xiaomay.blog.content.article.api.dto.CreateArticleRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.article.api.dto.UpdateArticleRequest;
import com.xiaomay.blog.content.article.domain.Article;
import com.xiaomay.blog.content.article.repository.ArticleRepository;
import com.xiaomay.blog.content.category.repository.CategoryRepository;
import com.xiaomay.blog.content.exception.ResourceNotFoundException;
import com.xiaomay.blog.content.tag.repository.TagRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

@Service
public class ArticleServiceImpl implements ArticleService {

    private final ArticleRepository articleRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;

    public ArticleServiceImpl(
            ArticleRepository articleRepository,
            CategoryRepository categoryRepository,
            TagRepository tagRepository
    ) {
        this.articleRepository = articleRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
    }

    @Override
    public ArticleResponse create(CreateArticleRequest request) {
        validateCategoryId(request.categoryId());
        List<Long> normalizedTagIds = normalizeAndValidateTagIds(request.tagIds());
        String slug = generateUniqueSlug(request.title(), null);
        LocalDateTime publishTime = LocalDateTime.now();

        Article article = new Article(
                null,
                request.title(),
                slug,
                request.coverImageUrl(),
                request.summary(),
                request.content(),
                request.status(),
                request.authorId(),
                null,
                request.categoryId(),
                null,
                normalizedTagIds,
                List.of(),
                publishTime,
                null,
                null
        );
        Article created = articleRepository.create(article);
        articleRepository.setArticleTags(created.id(), normalizedTagIds);
        return findById(created.id());
    }

    @Override
    public ArticleResponse findById(Long id) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + id));
        return toResponse(article);
    }

    @Override
    public ArticleResponse findBySlug(String slugOrId) {
        if (slugOrId == null || slugOrId.isBlank()) {
            throw new ResourceNotFoundException("Article not found: " + slugOrId);
        }

        Article bySlug = articleRepository.findBySlug(slugOrId.trim()).orElse(null);
        if (bySlug != null) {
            return toResponse(bySlug);
        }

        Long id = parsePositiveLong(slugOrId.trim());
        if (id != null) {
            return findById(id);
        }

        throw new ResourceNotFoundException("Article not found: " + slugOrId);
    }

    @Override
    public PageResponse<ArticleResponse> findPage(
            int page,
            int size,
            Long categoryId,
            Long tagId,
            Long authorId,
            String status,
            String keyword
    ) {
        String normalizedStatus = normalizeStatus(status);
        String normalizedKeyword = normalizeKeyword(keyword);
        int offset = (page - 1) * size;
        List<ArticleResponse> items = articleRepository.findPage(
                        offset,
                        size,
                        categoryId,
                        tagId,
                        authorId,
                        normalizedStatus,
                        normalizedKeyword
                )
                .stream()
                .map(this::toResponse)
                .toList();
        long total = articleRepository.count(categoryId, tagId, authorId, normalizedStatus, normalizedKeyword);
        return new PageResponse<>(items, total, page, size);
    }

    @Override
    public ArticleResponse update(Long id, UpdateArticleRequest request) {
        validateCategoryId(request.categoryId());
        List<Long> normalizedTagIds = normalizeAndValidateTagIds(request.tagIds());

        Article oldArticle = articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Article not found: " + id));

        String slug = generateUniqueSlug(request.title(), id);

        Article toUpdate = new Article(
                oldArticle.id(),
                request.title(),
                slug,
                request.coverImageUrl(),
                request.summary(),
                request.content(),
                request.status(),
                oldArticle.authorId(),
                oldArticle.authorName(),
                request.categoryId(),
                null,
                normalizedTagIds,
                List.of(),
                request.publishTime(),
                oldArticle.createdAt(),
                oldArticle.updatedAt()
        );
        boolean updated = articleRepository.update(toUpdate);
        if (!updated) {
            throw new ResourceNotFoundException("Article not found: " + id);
        }
        articleRepository.setArticleTags(id, normalizedTagIds);
        return findById(id);
    }

    @Override
    public void delete(Long id) {
        boolean deleted = articleRepository.deleteById(id);
        if (!deleted) {
            throw new ResourceNotFoundException("Article not found: " + id);
        }
    }

    @Override
    public int backfillSlugs() {
        if (!articleRepository.hasSlugColumn()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Column `slug` not found in table `article`, please run upgrade_20260223_article_slug.sql first"
            );
        }
        List<Article> targets = articleRepository.findAllWithoutSlug();
        int updated = 0;
        for (Article item : targets) {
            String slug = generateUniqueSlug(item.title(), item.id());
            updated += articleRepository.updateSlug(item.id(), slug);
        }
        return updated;
    }

    @Override
    public ArticleStatsResponse stats() {
        return new ArticleStatsResponse(
                articleRepository.count(null, null, null, null, null),
                articleRepository.countTodayCreated()
        );
    }

    private void validateCategoryId(Long categoryId) {
        if (categoryId == null) {
            return;
        }
        if (categoryId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "categoryId must be > 0");
        }
        categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category not found: " + categoryId));
    }

    private List<Long> normalizeAndValidateTagIds(List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return List.of();
        }
        List<Long> normalized = new LinkedHashSet<>(tagIds).stream().toList();
        for (Long tagId : normalized) {
            if (tagId == null || tagId <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tagIds must be > 0");
            }
            tagRepository.findById(tagId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tag not found: " + tagId));
        }
        return normalized;
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return null;
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!"DRAFT".equals(normalized) && !"PUBLISHED".equals(normalized) && !"OFFLINE".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status must be DRAFT, PUBLISHED or OFFLINE");
        }
        return normalized;
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String normalized = keyword.trim();
        return normalized.isBlank() ? null : normalized.toLowerCase(Locale.ROOT);
    }

    private String generateUniqueSlug(String title, Long excludeId) {
        String base = slugify(title);
        String candidate = base;
        int suffix = 2;
        while (articleRepository.existsBySlug(candidate, excludeId)) {
            candidate = base + "-" + suffix;
            suffix++;
        }
        return candidate;
    }

    private String slugify(String title) {
        if (title == null) {
            return "post";
        }
        String normalized = title.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s-]", " ")
                .trim()
                .replaceAll("\\s+", "-")
                .replaceAll("-+", "-");
        if (normalized.isBlank()) {
            return "post";
        }
        return normalized.length() > 80 ? normalized.substring(0, 80) : normalized;
    }

    private Long parsePositiveLong(String value) {
        try {
            long parsed = Long.parseLong(value);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private ArticleResponse toResponse(Article article) {
        return new ArticleResponse(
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
                article.tagIds(),
                article.tagNames(),
                article.publishTime(),
                article.createdAt(),
                article.updatedAt()
        );
    }
}
