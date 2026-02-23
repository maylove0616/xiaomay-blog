package com.xiaomay.blog.content.file.domain;

public record StoredFile(
        String objectKey,
        String url,
        long size,
        String contentType
) {
}
