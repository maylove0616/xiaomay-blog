package com.xiaomay.blog.auth.security;

public record SecurityUserPrincipal(
        Long userId,
        String username,
        String role
) {
}
