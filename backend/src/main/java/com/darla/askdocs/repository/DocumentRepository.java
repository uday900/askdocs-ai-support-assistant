package com.darla.askdocs.repository;

import com.darla.askdocs.entity.Document;
import java.util.UUID;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends org.springframework.data.jpa.repository.JpaRepository<Document, UUID> {

    List<Document> findByCompanyIdOrderByCreatedAtDesc(UUID companyId);

    Optional<Document> findByIdAndCompanyId(UUID id, UUID companyId);

}
