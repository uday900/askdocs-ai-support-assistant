package com.darla.askdocs.dto.common;

import java.time.Instant;
import java.util.UUID;

public record ConversationSummaryDto(
        UUID sessionId,
        String firstQuestion,
        Instant startedAt,
        long messageCount,
        boolean answered
) {
}
