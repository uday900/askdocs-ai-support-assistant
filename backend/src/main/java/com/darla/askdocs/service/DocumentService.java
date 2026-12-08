package com.darla.askdocs.service;

import com.darla.askdocs.dto.document.DocumentIngestionRequestedEvent;
import com.darla.askdocs.dto.common.PagedResponse;
import com.darla.askdocs.entity.Document;
import com.darla.askdocs.exception.AskDocksException;
import com.darla.askdocs.enums.DocumentStatus;
import com.darla.askdocs.repository.DocumentRepository;
import com.darla.askdocs.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

import static com.darla.askdocs.utils.SecurityUtils.getCurrentCompanyId;
import static com.darla.askdocs.enums.ErrorCode.INVALID_PARAMETER;
import static com.darla.askdocs.enums.ErrorCode.INTERNAL_SERVER_ERROR;
import static com.darla.askdocs.enums.ErrorCode.RESOURCE_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final CompanyService companyService;
    private final FileStorageService storageService;
    private final IngestionService ingestionService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Document upload(MultipartFile file) {

        UUID companyId = getCurrentCompanyId();
        companyService.getCompanyDetails(companyId);

        if (file.isEmpty()) {
            throw badRequest("File is empty");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null || originalName.isBlank()) {
            throw badRequest("File name is required");
        }
        String extension = detectExtension(file, originalName);

        UUID id = UUID.randomUUID();
        Path path = storageService.save(companyId, id, extension, file);

        try {
            Document doc = new Document();
            doc.setId(id);
            doc.setCompanyId(companyId);
            doc.setFileName(originalName.length() > 255 ? originalName.substring(0, 255) : originalName);
            doc.setContentType(contentTypeFor(extension));
            doc.setSizeBytes(file.getSize());
            doc.setStoragePath(path.toString());
            doc.setStatus(DocumentStatus.PROCESSING);

            Document savedDocument = documentRepository.save(doc);

            eventPublisher.publishEvent(
                    new DocumentIngestionRequestedEvent(savedDocument.getId())
            );

            return savedDocument;

        } catch (RuntimeException e) {
            storageService.deleteQuietly(path.toString());
            throw e;
        }


    }

    @Transactional(readOnly = true)
    public PagedResponse<com.darla.askdocs.dto.document.DocumentResponse> list(
            int page,
            int size,
            DocumentStatus status,
            String search
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw badRequest("Page must be zero or greater and size must be between 1 and 100");
        }

        String normalizedSearch = search == null || search.isBlank()
                ? ""
                : "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
        Page<Document> result = documentRepository.findByCompanyIdAndFilters(
                SecurityUtils.getCurrentCompanyId(),
                status,
                normalizedSearch,
                PageRequest.of(page, size)
        );
        return new PagedResponse<>(
                result.getContent().stream()
                        .map(com.darla.askdocs.dto.document.DocumentResponse::from)
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional
    public void delete(UUID id) {
        UUID companyId = SecurityUtils.getCurrentCompanyId();

        Document doc = documentRepository
                .findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Document not found"
                ));
        if (documentRepository.countByCompanyId(companyId) <= 1) {
            throw badRequest("At least one document must remain");
        }
        ingestionService.deleteDocumentChunks(id, companyId);

        documentRepository.delete(doc);

        storageService.deleteQuietly(doc.getStoragePath());
    }

    private String detectExtension(MultipartFile file, String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(1024);
            if (lower.endsWith(".pdf")) {
                if (head.length >= 5 && new String(head, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) return ".pdf";
                throw badRequest("File is not a valid PDF");
            }
            if (lower.endsWith(".docx")) {
                if (head.length >= 4
                        && head[0] == 'P' && head[1] == 'K'
                        && (head[2] == 3 || head[2] == 5 || head[2] == 7)
                        && (head[3] == 4 || head[3] == 6 || head[3] == 8)) {
                    return ".docx";
                }
                throw badRequest("File is not a valid DOCX document");
            }
            if (lower.endsWith(".txt")) {
                for (byte b : head) if (b == 0) throw badRequest("File is not plain text");
                return ".txt";
            }
        } catch (IOException e) {
            throw new AskDocksException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    INTERNAL_SERVER_ERROR,
                    "Could not read uploaded file",
                    e
            );
        }
        throw badRequest("Only PDF, DOCX, and TXT files are supported");
    }

    private String contentTypeFor(String extension) {
        return switch (extension) {
            case ".pdf" -> "application/pdf";
            case ".docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case ".txt" -> "text/plain";
            default -> throw badRequest("Unsupported file type");
        };
    }

    private AskDocksException badRequest(String message) {
        return new AskDocksException(HttpStatus.BAD_REQUEST, INVALID_PARAMETER, message);
    }

}
