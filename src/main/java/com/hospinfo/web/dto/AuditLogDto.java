package com.hospinfo.web.dto;

import java.time.Instant;

public record AuditLogDto(
        Long id,
        String actorName,
        String actorRole,
        String action,
        String objectType,
        Long objectId,
        String details,
        Instant createdAt
) {}