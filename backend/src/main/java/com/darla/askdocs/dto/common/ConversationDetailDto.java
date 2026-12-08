package com.darla.askdocs.dto.common;

import java.util.List;
import java.util.UUID;

public record ConversationDetailDto(
        UUID sessionId,
        List<ConversationMessageDto> messages
) {
}
