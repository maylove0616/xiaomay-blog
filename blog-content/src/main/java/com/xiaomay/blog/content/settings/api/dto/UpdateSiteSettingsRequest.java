package com.xiaomay.blog.content.settings.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateSiteSettingsRequest(
        @NotBlank(message = "blogName must not be blank")
        @Size(max = 64, message = "blogName length must be <= 64")
        String blogName,
        @NotBlank(message = "blogSubtitle must not be blank")
        @Size(max = 120, message = "blogSubtitle length must be <= 120")
        String blogSubtitle,
        @Size(max = 500, message = "notice length must be <= 500")
        String notice,
        boolean openRegister,
        boolean allowComment,
        @Min(value = 1, message = "homePageSize must be > 0")
        @Max(value = 100, message = "homePageSize must be <= 100")
        int homePageSize,
        boolean showFooterCard
) {
}
