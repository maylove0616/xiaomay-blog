package com.xiaomay.blog.content.tag.api.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchDeleteTagsRequest(
        @NotEmpty(message = "ids must not be empty")
        List<Long> ids
) {
}
