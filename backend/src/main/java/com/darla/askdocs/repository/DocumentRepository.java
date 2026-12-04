package com.darla.askdocs.repository;

import com.darla.askdocs.entity.Document;
import com.darla.askdocs.enums.DocumentStatus;
import java.util.UUID;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends org.springframework.data.jpa.repository.JpaRepository<Document, UUID> {

    List<Document> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);

    Optional<Document> findByIdAndCompanyId(UUID id, UUID companyId);

    long countByCompanyIdAndStatus(UUID companyId, DocumentStatus status);

    long countByCompanyIdAndStatusAndCreatedAtAfter(UUID companyId, DocumentStatus status, java.time.Instant createdAt);

    List<Document> findTop5ByCompanyIdOrderByCreatedAtDesc(UUID companyId);

}
