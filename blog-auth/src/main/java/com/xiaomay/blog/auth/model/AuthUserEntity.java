package com.xiaomay.blog.auth.model;

import java.time.LocalDateTime;

public record AuthUserEntity(
        Long id,
        String username,
        String passwordHash,
        String nickname,
        String email,
        String role,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
