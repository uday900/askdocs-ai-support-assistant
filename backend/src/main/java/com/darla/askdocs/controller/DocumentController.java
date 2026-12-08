package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.common.PagedResponse;
import com.darla.askdocs.dto.document.DocumentResponse;
import com.darla.askdocs.enums.DocumentStatus;
import com.darla.askdocs.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping(ApiEndpoint.DOCUMENT)
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Upload, list, and delete company documents")
public class DocumentController {

    private final DocumentService service;

    @Operation(
            summary = "Upload a document",
            description = "Uploads a PDF, DOCX, or TXT document for the authenticated company."
    )
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentResponse>> upload(
            @RequestPart("file")
            @Parameter(
                    description = "Document file to upload",
                    required = true
            )
            MultipartFile file
    ) {
        DocumentResponse response = DocumentResponse.from(service.upload(file));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Successfully uploaded document"));
    }

    @Operation(summary = "List documents", description = "Returns a filtered page of documents belonging to the authenticated company.")
    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<DocumentResponse>>> list(
            @Parameter(description = "Zero-based page number")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Number of documents per page (1-100)")
            @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "Filter by document status")
            @RequestParam(required = false) DocumentStatus status,
            @Parameter(description = "Case-insensitive filename search")
            @RequestParam(required = false) String search
    ) {
        PagedResponse<DocumentResponse> documents = service.list(page, size, status, search);
        return ResponseEntity.ok(ApiResponse.success(documents, "Successfully fetched documents"));
    }

    @Operation(summary = "Delete a document", description = "Deletes a document by its ID for the authenticated company.")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @Parameter(description = "ID of the document to delete", required = true)
            @PathVariable UUID id
    ) {
        service.delete(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("Successfully deleted document"));
    }
}
