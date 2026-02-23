package com.xiaomay.blog.auth.api.dto;

import java.time.LocalDateTime;

public record UserProfileResponse(
        Long userId,
        String username,
        String nickname,
        String email,
        String role,
        String status,
        LocalDateTime createdAt
) {
}
