package com.xiaomay.blog.content.file.api.dto;

public record FileUploadResponse(
        String filename,
        String url,
        long size,
        String contentType
) {
}
