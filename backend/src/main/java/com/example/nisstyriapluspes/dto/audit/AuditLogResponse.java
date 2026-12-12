package com.example.nisstyriapluspes.dto.audit;

import com.example.nisstyriapluspes.enums.AuditAction;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        String username,
        String targetUsername,
        AuditAction action,
        String description,
        String entityType,
        Long entityId,
        boolean success,
        Instant createdAt
) {
}