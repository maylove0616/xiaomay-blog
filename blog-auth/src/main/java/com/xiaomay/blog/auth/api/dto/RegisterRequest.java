package com.xiaomay.blog.auth.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "username must not be blank")
        @Size(min = 4, max = 64, message = "username length must be 4-64")
        String username,
        @NotBlank(message = "password must not be blank")
        @Size(min = 6, max = 32, message = "password length must be 6-32")
        String password,
        @Size(max = 64, message = "nickname length must be <= 64")
        String nickname,
        @Email(message = "email format is invalid")
        @Size(max = 128, message = "email length must be <= 128")
        String email
) {
}
