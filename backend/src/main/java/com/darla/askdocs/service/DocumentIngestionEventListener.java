package com.darla.askdocs.service;

import com.darla.askdocs.dto.document.DocumentIngestionRequestedEvent;
import com.darla.askdocs.entity.Document;
import com.darla.askdocs.enums.DocumentStatus;
import com.darla.askdocs.repository.DocumentRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentIngestionEventListener {

    private final DocumentRepository documentRepository;
    private final IngestionService ingestionService;

    @Async("documentIngestionExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleDocumentIngestion(
            DocumentIngestionRequestedEvent event) {

        UUID documentId = event.documentId();

        try {
            Document document = documentRepository.findById(documentId)
                    .orElseThrow(() ->
                            new EntityNotFoundException("Document not found")
                    );

            int chunks = ingestionService.ingest(document);

            document.setStatus(DocumentStatus.READY);
            document.setChunkCount(chunks);
            documentRepository.save(document);

            log.info(
                    "Document ingested successfully. ID: {}, Chunks: {}",
                    documentId,
                    chunks
            );

        } catch (Exception e) {

            log.error(
                    "Document ingestion failed. ID: {}",
                    documentId,
                    e
            );

            documentRepository.findById(documentId).ifPresent(document -> {
                document.setStatus(DocumentStatus.FAILED);
                documentRepository.save(document);
            });
        }
    }
}
