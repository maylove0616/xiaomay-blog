package com.xiaomay.blog.content.article.api;

import com.xiaomay.blog.content.article.api.dto.ArticleResponse;
import com.xiaomay.blog.content.article.api.dto.ArticleStatsResponse;
import com.xiaomay.blog.content.article.api.dto.CreateArticleRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.article.api.dto.UpdateArticleRequest;
import com.xiaomay.blog.content.article.service.ArticleService;
import com.xiaomay.blog.content.security.SecurityUserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Validated
@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ArticleResponse create(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @Valid @RequestBody CreateArticleRequest request
    ) {
        CreateArticleRequest trustedRequest = new CreateArticleRequest(
                request.title(),
                request.coverImageUrl(),
                request.summary(),
                request.content(),
                request.status(),
                principal.userId(),
                request.categoryId(),
                request.tagIds(),
                request.publishTime()
        );
        return articleService.create(trustedRequest);
    }

    @GetMapping("/{id}")
    public ArticleResponse findById(@PathVariable("id") Long id) {
        return articleService.findById(id);
    }

    @GetMapping("/slug/{slugOrId}")
    public ArticleResponse findBySlug(@PathVariable("slugOrId") String slugOrId) {
        return articleService.findBySlug(slugOrId);
    }

    @GetMapping
    public PageResponse<ArticleResponse> findPage(
            @RequestParam(name = "page", defaultValue = "1") @Min(value = 1, message = "page must be >= 1") int page,
            @RequestParam(name = "size", defaultValue = "10") @Min(value = 1, message = "size must be >= 1") int size,
            @RequestParam(name = "categoryId", required = false) @Min(value = 1, message = "categoryId must be >= 1") Long categoryId,
            @RequestParam(name = "tagId", required = false) @Min(value = 1, message = "tagId must be >= 1") Long tagId,
            @RequestParam(name = "authorId", required = false) @Min(value = 1, message = "authorId must be >= 1") Long authorId,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "keyword", required = false) String keyword
    ) {
        return articleService.findPage(page, size, categoryId, tagId, authorId, status, keyword);
    }

    @GetMapping("/stats")
    public ArticleStatsResponse stats() {
        return articleService.stats();
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ArticleResponse update(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateArticleRequest request
    ) {
        assertArticleOwner(id, principal.userId());
        return articleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("isAuthenticated()")
    public void delete(
            @AuthenticationPrincipal SecurityUserPrincipal principal,
            @PathVariable("id") Long id
    ) {
        assertArticleOwner(id, principal.userId());
        articleService.delete(id);
    }

    @PostMapping("/slug/backfill")
    @PreAuthorize("hasAuthority('perm:article:write')")
    public Map<String, Integer> backfillSlugs() {
        return Map.of("updated", articleService.backfillSlugs());
    }

    private void assertArticleOwner(Long articleId, Long userId) {
        ArticleResponse article = articleService.findById(articleId);
        if (!article.authorId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only author can modify this article");
        }
    }
}
