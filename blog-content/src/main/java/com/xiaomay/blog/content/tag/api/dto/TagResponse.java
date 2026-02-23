package com.xiaomay.blog.content.tag.api.dto;

import java.time.LocalDateTime;

public record TagResponse(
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
