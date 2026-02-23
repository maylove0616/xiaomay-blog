package com.xiaomay.blog.content.tag.domain;

import java.time.LocalDateTime;

public record Tag(
        Long id,
        String name,
        String description,
        Integer sort,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
