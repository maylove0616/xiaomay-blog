package com.xiaomay.blog.auth.model;

import java.util.List;

public record AuthUser(
        Long userId,
        String username,
        String role,
        List<String> permissions
) {
}
