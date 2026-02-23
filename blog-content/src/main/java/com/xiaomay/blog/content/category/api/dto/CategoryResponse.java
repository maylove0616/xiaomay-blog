package com.xiaomay.blog.content.category.api.dto;

import java.time.LocalDateTime;

public record CategoryResponse(
        Long id,
        String name,
        String description,
        Integer sort,
        String status,
        long articleCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
