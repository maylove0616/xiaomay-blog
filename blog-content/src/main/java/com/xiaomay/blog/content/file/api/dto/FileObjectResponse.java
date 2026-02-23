package com.xiaomay.blog.content.file.api.dto;

import java.time.LocalDateTime;

public record FileObjectResponse(
        Long id,
        String bizType,
        String originName,
        String objectKey,
        Long size,
        String contentType,
        String url,
        Long uploaderId,
        LocalDateTime createdAt
) {
}
