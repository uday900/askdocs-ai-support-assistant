package com.darla.askdocs.repository;

import com.darla.askdocs.entity.Document;
import com.darla.askdocs.enums.DocumentStatus;
import java.util.UUID;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DocumentRepository extends org.springframework.data.jpa.repository.JpaRepository<Document, UUID> {

    List<Document> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);

    @Query("""
            SELECT d FROM Document d
            WHERE d.companyId = :companyId
              AND (:status IS NULL OR d.status = :status)
              AND (:search = '' OR LOWER(d.fileName) LIKE :search)
            ORDER BY d.createdAt DESC
            """)
    Page<Document> findByCompanyIdAndFilters(
            @Param("companyId") UUID companyId,
            @Param("status") DocumentStatus status,
            @Param("search") String search,
            Pageable pageable
    );

    long countByCompanyId(UUID companyId);

    Optional<Document> findByIdAndCompanyId(UUID id, UUID companyId);

    long countByCompanyIdAndStatus(UUID companyId, DocumentStatus status);

    long countByCompanyIdAndStatusAndCreatedAtAfter(UUID companyId, DocumentStatus status, java.time.Instant createdAt);

    List<Document> findTop5ByCompanyIdOrderByCreatedAtDesc(UUID companyId);

}
