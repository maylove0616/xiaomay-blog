package com.xiaomay.blog.auth.api.dto;

public record RegisterResponse(
        Long userId,
        String username,
        String nickname,
        String email,
        String role
) {
}
