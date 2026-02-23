package com.xiaomay.blog.auth.api.dto;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Long operatorId,
        String operatorUsername,
        String operatorRole,
        String action,
        String targetType,
        String targetId,
        String detail,
        LocalDateTime createdAt
) {
}
