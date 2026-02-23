package com.xiaomay.blog.content.file.domain;

import java.time.LocalDateTime;

public record FileObject(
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
