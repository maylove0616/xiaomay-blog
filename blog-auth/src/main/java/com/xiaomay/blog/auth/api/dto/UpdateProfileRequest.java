package com.xiaomay.blog.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 64, message = "nickname length must be <= 64")
        String nickname,
        @Email(message = "email format is invalid")
        @Size(max = 128, message = "email length must be <= 128")
        String email
) {
}
