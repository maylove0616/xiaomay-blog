package com.xiaomay.blog.auth.api.dto;

public record AuthStatsResponse(
        long totalUsers,
        long todayLoginUsers
) {
}
