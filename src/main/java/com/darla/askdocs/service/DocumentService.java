package com.darla.askdocs.service;

import com.darla.askdocs.entity.Document;
import com.darla.askdocs.repository.DocumentRepository;
import com.darla.askdocs.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static com.darla.askdocs.utils.SecurityUtils.getCurrentCompanyId;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final CompanyService companyService;
    private final FileStorageService storageService;
    private final IngestionService ingestionService;

    @Transactional
    public Document upload(MultipartFile file) {

        UUID companyId = getCurrentCompanyId();
        companyService.getCompanyDetails(companyId);

        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        String originalName = file.getOriginalFilename();
        String extension = detectExtension(file, originalName);

        UUID id = UUID.randomUUID();
        Path path = storageService.save(companyId, id, extension, file);

        try {
            Document doc = new Document();
            doc.setId(id);
            doc.setCompanyId(companyId);
            doc.setFileName(originalName.length() > 255 ? originalName.substring(0, 255) : originalName);
            doc.setContentType(extension.equals(".pdf") ? "application/pdf" : "text/plain");
            doc.setSizeBytes(file.getSize());
            doc.setStoragePath(path.toString());

            Document savedDocument = documentRepository.save(doc);

            if (extension.equals(".txt")) {
                int chunks = ingestionService.ingest(savedDocument);

                System.out.println(
                        "Document ingested successfully. Chunks: " + chunks
                );
            }

            return savedDocument;

        } catch (RuntimeException e) {
            storageService.deleteQuietly(path.toString());
            throw e;
        }


    }

    @Transactional(readOnly = true)
    public List<Document> list() {
        return documentRepository.findByCompanyIdOrderByCreatedAtDesc(SecurityUtils.getCurrentCompanyId());
    }

    @Transactional
    public void delete(UUID id) {
        Document doc = documentRepository.findByIdAndCompanyId(id, SecurityUtils.getCurrentCompanyId())
                .orElseThrow(() -> new RuntimeException("Document not found"));

        documentRepository.delete(doc);
        storageService.deleteQuietly(doc.getStoragePath());
    }

    private String detectExtension(MultipartFile file, String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        try (InputStream in = file.getInputStream()) {
            byte[] head = in.readNBytes(1024);
            if (lower.endsWith(".pdf")) {
                if (head.length >= 5 && new String(head, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) return ".pdf";
                throw new IllegalArgumentException("File is not a valid PDF");
            }
            if (lower.endsWith(".txt")) {
                for (byte b : head) if (b == 0) throw new IllegalArgumentException("File is not plain text");
                return ".txt";
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        throw new IllegalArgumentException("Only PDF and TXT files are supported");
    }

}
