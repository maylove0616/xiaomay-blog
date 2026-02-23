package com.xiaomay.blog.content.security;

public record SecurityUserPrincipal(
        Long userId,
        String username,
        String role
) {
}
