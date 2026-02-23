package com.xiaomay.blog.auth.api.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateUserRoleRequest(
        @NotBlank(message = "role must not be blank")
        String role
) {
}
