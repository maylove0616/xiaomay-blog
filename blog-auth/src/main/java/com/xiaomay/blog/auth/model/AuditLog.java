package com.xiaomay.blog.auth.model;

import java.time.LocalDateTime;

public record AuditLog(
        Long id,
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
