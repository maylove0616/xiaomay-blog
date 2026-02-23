package com.xiaomay.blog.content.article.api.dto;

public record ArticleStatsResponse(
        long totalArticles,
        long todayNewArticles
) {
}
