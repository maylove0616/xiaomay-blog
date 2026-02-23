package com.xiaomay.blog.comment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateCommentStatusRequest(
        @NotBlank(message = "status must not be blank")
        @Pattern(regexp = "NORMAL|HIDDEN", message = "status must be NORMAL or HIDDEN")
        String status
) {
}
