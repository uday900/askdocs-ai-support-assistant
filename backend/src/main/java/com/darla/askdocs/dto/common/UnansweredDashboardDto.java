package com.darla.askdocs.dto.common;

import java.time.Instant;
import java.util.UUID;

public record UnansweredDashboardDto(
        UUID id,
        String question,
        Instant askedAt
) {}
