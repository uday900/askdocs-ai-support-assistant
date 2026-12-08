package com.darla.askdocs.repository;

import com.darla.askdocs.entity.QuestionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

public interface QuestionLogRepository extends JpaRepository<QuestionLog, UUID> {

    List<QuestionLog> findByCompanyIdAndSessionIdAndAnsweredTrueAndCreatedAtAfterOrderByCreatedAtDesc(
            UUID companyId, UUID sessionId, Instant since, Pageable pageable);

    Page<QuestionLog> findByCompanyIdAndAnsweredFalseOrderByCreatedAtDesc(UUID companyId, Pageable pageable);

    List<QuestionLog> findTop5ByCompanyIdAndAnsweredFalseOrderByCreatedAtDesc(UUID companyId);

    @Query(value = """
            WITH session_summaries AS (
                SELECT session_id,
                       (array_agg(question ORDER BY created_at ASC, id ASC))[1] AS first_question,
                       MIN(created_at) AS started_at,
                       COUNT(*) AS message_count,
                       BOOL_AND(answered) AS all_answered,
                       BOOL_OR(question ILIKE CONCAT('%', CAST(:search AS text), '%')) AS matches_search
                FROM question_logs
                WHERE company_id = :companyId
                GROUP BY session_id
            )
            SELECT session_id AS "sessionId",
                   first_question AS "firstQuestion",
                   started_at AS "startedAt",
                   message_count AS "messageCount",
                   all_answered AS "answered"
            FROM session_summaries
            WHERE (CAST(:fromDate AS date) IS NULL OR started_at >= CAST(:fromDate AS date))
              AND (CAST(:toDate AS date) IS NULL
                   OR started_at < CAST(:toDate AS date) + INTERVAL '1 day')
              AND (CAST(:answered AS boolean) IS NULL
                   OR all_answered = CAST(:answered AS boolean))
              AND (CAST(:search AS text) = '' OR matches_search)
            ORDER BY started_at DESC
            """,
            countQuery = """
                    WITH session_summaries AS (
                        SELECT session_id,
                               MIN(created_at) AS started_at,
                               BOOL_AND(answered) AS all_answered,
                               BOOL_OR(question ILIKE CONCAT('%', CAST(:search AS text), '%')) AS matches_search
                        FROM question_logs
                        WHERE company_id = :companyId
                        GROUP BY session_id
                    )
                    SELECT COUNT(*)
                    FROM session_summaries
                    WHERE (CAST(:fromDate AS date) IS NULL OR started_at >= CAST(:fromDate AS date))
                      AND (CAST(:toDate AS date) IS NULL
                           OR started_at < CAST(:toDate AS date) + INTERVAL '1 day')
                      AND (CAST(:answered AS boolean) IS NULL
                           OR all_answered = CAST(:answered AS boolean))
                      AND (CAST(:search AS text) = '' OR matches_search)
                    """,
            nativeQuery = true)
    Page<ConversationSummaryProjection> findConversationSummaries(
            @Param("companyId") UUID companyId,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate,
            @Param("search") String search,
            @Param("answered") Boolean answered,
            Pageable pageable
    );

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
