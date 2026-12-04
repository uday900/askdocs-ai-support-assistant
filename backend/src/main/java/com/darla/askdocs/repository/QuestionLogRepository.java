package com.darla.askdocs.repository;

import com.darla.askdocs.entity.QuestionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.*;

public interface QuestionLogRepository extends JpaRepository<QuestionLog, UUID> {

    List<QuestionLog> findByCompanyIdAndSessionIdAndAnsweredTrueAndCreatedAtAfterOrderByCreatedAtDesc(
            UUID companyId, UUID sessionId, Instant since, Pageable pageable);

    Page<QuestionLog> findByCompanyIdAndAnsweredFalseOrderByCreatedAtDesc(UUID companyId, Pageable pageable);

    List<QuestionLog> findTop5ByCompanyIdAndAnsweredFalseOrderByCreatedAtDesc(UUID companyId);

    @Query(value = """
            SELECT
                COUNT(DISTINCT CASE
                    WHEN created_at >= :currentStart AND created_at < :now
                    THEN session_id END) AS "currentConversations",
                COUNT(DISTINCT CASE
                    WHEN created_at >= :previousStart AND created_at < :currentStart
                    THEN session_id END) AS "previousConversations",
                COUNT(*) FILTER (
                    WHERE created_at >= :currentStart AND created_at < :now
                ) AS "currentQuestions",
                COUNT(*) FILTER (
                    WHERE created_at >= :previousStart AND created_at < :currentStart
                ) AS "previousQuestions",
                COUNT(*) FILTER (
                    WHERE answered = true
                      AND created_at >= :currentStart AND created_at < :now
                ) AS "currentAnswered",
                COUNT(*) FILTER (
                    WHERE answered = true
                      AND created_at >= :previousStart AND created_at < :currentStart
                ) AS "previousAnswered",
                AVG(response_ms) FILTER (
                    WHERE response_ms IS NOT NULL
                      AND created_at >= :currentStart AND created_at < :now
                ) AS "currentAvgResponseMs",
                AVG(response_ms) FILTER (
                    WHERE response_ms IS NOT NULL
                      AND created_at >= :previousStart AND created_at < :currentStart
                ) AS "previousAvgResponseMs"
            FROM question_logs
            WHERE company_id = :companyId
            """, nativeQuery = true)
    DashboardMetricsRow getDashboardMetrics(
            UUID companyId,
            Instant previousStart,
            Instant currentStart,
            Instant now
    );

    interface DashboardMetricsRow {
        Long getCurrentConversations();
        Long getPreviousConversations();
        Long getCurrentQuestions();
        Long getPreviousQuestions();
        Long getCurrentAnswered();
        Long getPreviousAnswered();
        Double getCurrentAvgResponseMs();
        Double getPreviousAvgResponseMs();
    }
}
