package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.document.DocumentResponse;
import com.darla.askdocs.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiEndpoint.DOCUMENT)
@RequiredArgsConstructor
@Tag(name = "Documents", description = "Upload, list, and delete company documents")
public class DocumentController {

    private final DocumentService service;

    @Operation(
            summary = "Upload a document",
            description = "Uploads a document for the authenticated company."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Document uploaded"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid file or request")
    })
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

    @Operation(summary = "List documents", description = "Returns documents belonging to the authenticated company.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Documents fetched")
    })
    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> list() {
        List<DocumentResponse> documents = service.list().stream().map(DocumentResponse::from).toList();
        return ResponseEntity.ok(ApiResponse.success(documents, "Successfully fetched documents"));
    }

    @Operation(summary = "Delete a document", description = "Deletes a document by its ID for the authenticated company.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Document deleted"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Document not found")
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @Parameter(description = "ID of the document to delete", required = true)
            @PathVariable UUID id
    ) {
        service.delete(id);
        return ResponseEntity.ok(ApiResponse.<Void>success("Successfully deleted document"));
    }
}
