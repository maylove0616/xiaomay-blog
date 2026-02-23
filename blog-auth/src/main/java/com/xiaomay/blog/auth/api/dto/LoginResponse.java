package com.xiaomay.blog.auth.api.dto;

import java.util.List;

public record LoginResponse(
        String accessToken,
        long expiresInSeconds,
        Long userId,
        String username,
        String role,
        List<String> permissions
) {
}
