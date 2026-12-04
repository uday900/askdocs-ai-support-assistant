package com.darla.askdocs.dto.common;

import java.time.Instant;

public record UnansweredQuestionDto(String question, Instant requestedDate) {
}
