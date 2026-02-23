package com.xiaomay.blog.content.settings.domain;

import java.time.LocalDateTime;

public record SiteSettingsEntity(
        String settingKey,
        String settingValue,
        Long updatedBy,
        LocalDateTime updatedAt
) {
}
