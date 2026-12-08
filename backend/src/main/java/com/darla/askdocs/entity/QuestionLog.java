package com.darla.askdocs.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.*;
import java.time.Instant;
import com.darla.askdocs.dto.chat.SourceDto;

@Entity
@Table(name = "question_logs")
@Getter @Setter @NoArgsConstructor
public class QuestionLog {

    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "company_id", nullable = false, updatable = false)
    private UUID companyId;

    @Column(name = "session_id", nullable = false, updatable = false)
    private UUID sessionId;

    @Column(nullable = false, length = 1000)
    private String question;

    @Column(columnDefinition = "text")
    private String answer;

    @Column(nullable = false)
    private boolean answered;

    @Column(name = "is_test", nullable = false)
    private boolean test;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<SourceDto> sources = new ArrayList<>();

    @Column(name = "top_score")
    private Double topScore;

    @Column(name = "response_ms")
    private Integer responseMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() { if (createdAt == null) createdAt = Instant.now(); }
}
