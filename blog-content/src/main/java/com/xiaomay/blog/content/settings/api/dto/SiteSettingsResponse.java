package com.xiaomay.blog.content.settings.api.dto;

public record SiteSettingsResponse(
        String blogName,
        String blogSubtitle,
        String notice,
        boolean openRegister,
        boolean allowComment,
        int homePageSize,
        boolean showFooterCard
) {
}
