package com.darla.askdocs.service;

import com.darla.askdocs.entity.Document;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IngestionService {

    private final VectorStore vectorStore;

    private final TokenTextSplitter textSplitter =
            TokenTextSplitter.builder()
                    .withChunkSize(800)
                    .withChunkOverlap(100)
                    .build();

    public int ingest(Document document) {

        if (!document.getFileName().toLowerCase().endsWith(".txt")) {
            throw new IllegalArgumentException(
                    "Only TXT files can be ingested currently"
            );
        }

        String content;

        try {
            content = Files.readString(
                    Path.of(document.getStoragePath()),
                    StandardCharsets.UTF_8
            );
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Failed to read document",
                    e
            );
        }

        if (content.isBlank()) {
            throw new IllegalArgumentException(
                    "Document contains no readable text"
            );
        }

        Map<String, Object> metadata = Map.of(
                "documentId", document.getId().toString(),
                "companyId", document.getCompanyId().toString(),
                "filename", document.getFileName()
        );

        org.springframework.ai.document.Document source =
                new org.springframework.ai.document.Document(
                        content,
                        metadata
                );

        List<org.springframework.ai.document.Document> chunks =
                textSplitter.apply(List.of(source));

        if (chunks.isEmpty()) {
            throw new IllegalArgumentException(
                    "No valid chunks generated"
            );
        }

        vectorStore.add(chunks);

        return chunks.size();
    }

    public void deleteDocumentChunks(UUID documentId, UUID companyId) {

        Filter.Expression filter = new Filter.Expression(
                Filter.ExpressionType.AND,
                new Filter.Expression(
                        Filter.ExpressionType.EQ,
                        new Filter.Key("documentId"),
                        new Filter.Value(documentId.toString())
                ),
                new Filter.Expression(
                        Filter.ExpressionType.EQ,
                        new Filter.Key("companyId"),
                        new Filter.Value(companyId.toString())
                )
        );

        vectorStore.delete(filter);
    }
}
