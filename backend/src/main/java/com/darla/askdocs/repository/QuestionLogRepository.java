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

    List<QuestionLog> findByCompanyIdAndSessionIdAndTestFalseOrderByCreatedAtAscIdAsc(
            UUID companyId, UUID sessionId);

    List<QuestionLog> findByCompanyIdAndSessionIdAndTestAndAnsweredTrueAndCreatedAtAfterOrderByCreatedAtDesc(
            UUID companyId, UUID sessionId, boolean test, Instant since, Pageable pageable);

    Page<QuestionLog> findByCompanyIdAndTestFalseAndAnsweredFalseOrderByCreatedAtDesc(
            UUID companyId, Pageable pageable);

    List<QuestionLog> findTop5ByCompanyIdAndTestFalseAndAnsweredFalseOrderByCreatedAtDesc(UUID companyId);



    @Query(
            value = """
        SELECT
            q.session_id AS "sessionId",
            q.question AS "firstQuestion",
            ql.started_at AS "startedAt",
            ql.total_questions AS "messageCount",
            ql.all_answered AS "allAnswered"
        FROM question_logs q
        JOIN (
            SELECT
                session_id,
                COUNT(*) AS total_questions,
                MIN(created_at) AS started_at,
                BOOL_AND(answered) AS all_answered
            FROM question_logs
            WHERE company_id = :companyId
              AND is_test = false
            GROUP BY session_id
        ) ql
            ON q.session_id = ql.session_id
           AND q.created_at = ql.started_at
        WHERE q.company_id = :companyId
          AND q.is_test = false
          AND (
              CAST(:fromDate AS date) IS NULL
              OR ql.started_at >= CAST(:fromDate AS date)
          )
          AND (
              CAST(:toDate AS date) IS NULL
              OR ql.started_at < CAST(:toDate AS date) + INTERVAL '1 day'
          )
          AND (
              CAST(:answered AS boolean) IS NULL
              OR ql.all_answered = CAST(:answered AS boolean)
          )
          AND (
              CAST(:search AS text) = ''
              OR EXISTS (
                  SELECT 1
                  FROM question_logs sq
                  WHERE sq.company_id = :companyId
                    AND sq.session_id = q.session_id
                    AND sq.is_test = false
                    AND sq.question ILIKE CONCAT('%', CAST(:search AS text), '%')
              )
          )
        ORDER BY ql.started_at DESC, q.id ASC
        """,

            countQuery = """
        SELECT COUNT(*)
        FROM (
            SELECT session_id
            FROM question_logs
            WHERE company_id = :companyId
              AND is_test = false
            GROUP BY session_id
            HAVING
                (
                    CAST(:fromDate AS date) IS NULL
                    OR MIN(created_at) >= CAST(:fromDate AS date)
                )
                AND (
                    CAST(:toDate AS date) IS NULL
                    OR MIN(created_at) < CAST(:toDate AS date) + INTERVAL '1 day'
                )
                AND (
                    CAST(:answered AS boolean) IS NULL
                    OR BOOL_AND(answered) = CAST(:answered AS boolean)
                )
                AND (
                    CAST(:search AS text) = ''
                    OR BOOL_OR(
                        question ILIKE CONCAT('%', CAST(:search AS text), '%')
                    )
                )
        ) sessions
        """,

            nativeQuery = true
    )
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
              AND is_test = false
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
