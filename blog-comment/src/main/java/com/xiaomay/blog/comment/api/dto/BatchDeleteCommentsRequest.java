package com.xiaomay.blog.comment.api.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchDeleteCommentsRequest(
        @NotEmpty(message = "ids must not be empty")
        List<Long> ids
) {
}
