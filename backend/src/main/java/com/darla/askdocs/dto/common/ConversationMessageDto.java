package com.darla.askdocs.dto.common;

import com.darla.askdocs.dto.chat.SourceDto;

import java.time.Instant;
import java.util.List;

public record ConversationMessageDto(
        String question,
        String answer,
        boolean answered,
        List<SourceDto> sources,
        Instant createdAt
) {
}
