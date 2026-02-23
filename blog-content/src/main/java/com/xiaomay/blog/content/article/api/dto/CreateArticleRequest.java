package com.xiaomay.blog.content.article.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public record CreateArticleRequest(
        @NotBlank(message = "title must not be blank")
        @Size(max = 200, message = "title length must be <= 200")
        String title,
        @Size(max = 1024, message = "coverImageUrl length must be <= 1024")
        String coverImageUrl,
        @Size(max = 500, message = "summary length must be <= 500")
        String summary,
        @NotBlank(message = "content must not be blank")
        String content,
        @NotBlank(message = "status must not be blank")
        @Pattern(regexp = "DRAFT|PUBLISHED|OFFLINE", message = "status must be DRAFT, PUBLISHED or OFFLINE")
        String status,
        @NotNull(message = "authorId must not be null")
        Long authorId,
        Long categoryId,
        List<Long> tagIds,
        LocalDateTime publishTime
) {
}
