package com.xiaomay.blog.comment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @NotNull(message = "articleId must not be null")
        Long articleId,
        Long parentId,
        Long userId,
        String username,
        @NotBlank(message = "content must not be blank")
        @Size(max = 1000, message = "content length must be <= 1000")
        String content
) {
}
