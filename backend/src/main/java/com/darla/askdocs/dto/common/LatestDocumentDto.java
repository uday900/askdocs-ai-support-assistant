package com.darla.askdocs.dto.common;

import java.time.Instant;
import java.util.UUID;

public record LatestDocumentDto(
        UUID id,
        String fileName,
        String type,
        long sizeBytes,
        String status,
        Instant createdAt
) {}
