package com.xiaomay.blog.content.article.domain;

import java.time.LocalDateTime;
import java.util.List;

public record Article(
        Long id,
        String title,
        String slug,
        String coverImageUrl,
        String summary,
        String content,
        String status,
        Long authorId,
        String authorName,
        Long categoryId,
        String categoryName,
        List<Long> tagIds,
        List<String> tagNames,
        LocalDateTime publishTime,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
