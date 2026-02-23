package com.xiaomay.blog.content.category.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCategoryRequest(
        @NotBlank(message = "name must not be blank")
        @Size(max = 64, message = "name length must be <= 64")
        String name,
        @Size(max = 255, message = "description length must be <= 255")
        String description,
        Integer sort,
        @Pattern(regexp = "ENABLED|DISABLED", message = "status must be ENABLED or DISABLED")
        String status
) {
}
