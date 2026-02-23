package com.xiaomay.blog.comment.domain;

import java.time.LocalDateTime;

public record Comment(
        Long id,
        Long articleId,
        Long parentId,
        Long userId,
        String username,
        String content,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
