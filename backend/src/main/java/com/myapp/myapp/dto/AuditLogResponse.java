package com.myapp.myapp.dto;

import java.time.Instant;
import java.util.Map;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String actorEmail,
        String action,
        String entityType,
        String entityId,
        Map<String, Object> metadata,
        Instant createdAt
) {
}

