package com.xiaomay.blog.content.category.domain;

import java.time.LocalDateTime;

public record Category(
        Long id,
        String name,
        String description,
        Integer sort,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
