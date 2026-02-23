package com.xiaomay.blog.content.article.service;

import com.xiaomay.blog.content.article.api.dto.ArticleResponse;
import com.xiaomay.blog.content.article.api.dto.ArticleStatsResponse;
import com.xiaomay.blog.content.article.api.dto.CreateArticleRequest;
import com.xiaomay.blog.content.article.api.dto.PageResponse;
import com.xiaomay.blog.content.article.api.dto.UpdateArticleRequest;

public interface ArticleService {

    ArticleResponse create(CreateArticleRequest request);

    ArticleResponse findById(Long id);

    ArticleResponse findBySlug(String slugOrId);

    PageResponse<ArticleResponse> findPage(
            int page,
            int size,
            Long categoryId,
            Long tagId,
            Long authorId,
            String status,
            String keyword
    );

    ArticleResponse update(Long id, UpdateArticleRequest request);

    void delete(Long id);

    int backfillSlugs();

    ArticleStatsResponse stats();
}
