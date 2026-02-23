package com.xiaomay.blog.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateUserStatusRequest(
        @NotBlank(message = "status must not be blank")
        String status
) {
}
