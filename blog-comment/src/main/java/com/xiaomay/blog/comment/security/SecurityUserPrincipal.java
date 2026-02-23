package com.xiaomay.blog.comment.security;

public record SecurityUserPrincipal(
        Long userId,
        String username,
        String role
) {
}
