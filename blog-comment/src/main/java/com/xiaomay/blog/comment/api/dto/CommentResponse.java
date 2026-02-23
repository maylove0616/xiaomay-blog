package com.xiaomay.blog.comment.api.dto;

import java.time.LocalDateTime;

public record CommentResponse(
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
