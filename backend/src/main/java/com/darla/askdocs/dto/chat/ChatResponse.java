package com.darla.askdocs.dto.chat;

import java.util.List;

public record ChatResponse(String sessionId, String answer, boolean answered, List<SourceDto> sources) {}
