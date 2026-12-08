package com.darla.askdocs.dto.document;

import com.darla.askdocs.entity.Document;
import com.darla.askdocs.enums.DocumentStatus;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(UUID id, String fileName, String fileType, long sizeBytes, DocumentStatus status,
                               String errorMessage, int chunkCount, Instant createdAt) {
    public static DocumentResponse from(Document d) {
        String fileType = switch (d.getContentType()) {
            case "application/pdf" -> "PDF";
            case "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "DOCX";
            case "text/plain" -> "TXT";
            default -> "FILE";
        };
        return new DocumentResponse(d.getId(), d.getFileName(), fileType, d.getSizeBytes(), d.getStatus(),
                d.getErrorMessage(), d.getChunkCount(), d.getCreatedAt());
    }
}
