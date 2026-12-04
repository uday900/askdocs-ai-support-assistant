package com.darla.askdocs.dto.common;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CompanyDashboardDto(
        UUID companyId,
        String companyName,
        String username,
        String email,
        long unreadNotifications,
        long totalDocsCount,
        DashboardMetrics metrics,
        List<LatestDocumentDto> latestDocuments,
        List<UnansweredDashboardDto> unansweredQuestions
) {
    public record DashboardMetrics(
            ConversationsMetric totalConversations,
            AnsweredByAiMetric answeredByAi,
            AvgResponseMetric avgResponseMs,
            KnowledgeSourcesMetric knowledgeSources
    ) {}

    public record ConversationsMetric(long value, Double changePct) {}

    public record AnsweredByAiMetric(double value, Double changePoints) {}

    public record AvgResponseMetric(Long value, Long changeMs) {}

    public record KnowledgeSourcesMetric(long value, long addedThisWeek) {}
}
