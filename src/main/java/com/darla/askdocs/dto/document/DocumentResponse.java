package com.darla.askdocs.dto.document;

import com.darla.askdocs.entity.Document;
import com.darla.askdocs.enums.DocumentStatus;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(UUID id, String fileName, long sizeBytes, DocumentStatus status,
                               String errorMessage, int chunkCount, Instant createdAt) {
    public static DocumentResponse from(Document d) {
        return new DocumentResponse(d.getId(), d.getFileName(), d.getSizeBytes(), d.getStatus(),
                d.getErrorMessage(), d.getChunkCount(), d.getCreatedAt());
    }
}
