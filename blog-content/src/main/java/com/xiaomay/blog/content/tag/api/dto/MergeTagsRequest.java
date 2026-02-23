package com.xiaomay.blog.content.tag.api.dto;

import jakarta.validation.constraints.NotNull;

public record MergeTagsRequest(
        @NotNull(message = "sourceTagId must not be null")
        Long sourceTagId,
        @NotNull(message = "targetTagId must not be null")
        Long targetTagId
) {
}
