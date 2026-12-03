package com.darla.askdocs.repository;

import com.darla.askdocs.entity.QuestionLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.*;

public interface QuestionLogRepository extends JpaRepository<QuestionLog, UUID> {

    List<QuestionLog> findByCompanyIdAndSessionIdAndAnsweredTrueAndCreatedAtAfterOrderByCreatedAtDesc(
            UUID companyId, UUID sessionId, Instant since, Pageable pageable);

    Page<QuestionLog> findByCompanyIdAndAnsweredFalseOrderByCreatedAtDesc(UUID companyId, Pageable pageable);
}
