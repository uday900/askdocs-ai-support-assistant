package com.darla.askdocs.repository;

import java.time.Instant;
import java.util.UUID;

public interface ConversationSummaryProjection {

    UUID getSessionId();

    String getFirstQuestion();

    Instant getStartedAt();

    Long getMessageCount();

    Boolean getAllAnswered();
}
