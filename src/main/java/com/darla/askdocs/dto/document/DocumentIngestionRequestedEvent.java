package com.darla.askdocs.dto.document;

import java.util.UUID;

public record DocumentIngestionRequestedEvent(UUID documentId) {
}
