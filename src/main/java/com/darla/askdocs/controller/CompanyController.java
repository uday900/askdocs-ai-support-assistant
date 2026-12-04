package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.common.UpdateAllowedOriginsRequest;
import com.darla.askdocs.dto.common.PagedResponse;
import com.darla.askdocs.dto.common.UnansweredQuestionDto;
import com.darla.askdocs.service.CompanyService;
import com.darla.askdocs.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoint.COMPANY)
@Tag(name = "Company", description = "Company related endpoints")
public class CompanyController {

    private final CompanyService companyService;

    @Operation(summary = "Get company details", description = "Fetches details of a company by its ID.")
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Company details fetched"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Company not found")
    })
    @GetMapping
    public ResponseEntity<ApiResponse> getCompanyDetails() {
        return ResponseEntity.ok(
                ApiResponse.success(
                        companyService.getCompanyDetails(SecurityUtils.getCurrentCompanyId()),
                        "Successfully fetched company details")
        );
    }

    @Operation(
            summary = "Get company embed snippet",
            description = "Returns a ready-to-paste script tag containing the company's public key."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Embed snippet fetched"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "Widget script URL is not configured")
    })
    @GetMapping("/embed-snippet")
    public ResponseEntity<ApiResponse<String>> getEmbedSnippet() {
        return ResponseEntity.ok(ApiResponse.success(
                companyService.getEmbedSnippet(SecurityUtils.getCurrentCompanyId()),
                "Successfully fetched company embed snippet"
        ));
    }

    @Operation(
            summary = "Replace company allowed origins",
            description = "Replaces the authenticated company's allowed origins. Send an empty list to remove all origins."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Allowed origins updated"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid request")
    })
    @PatchMapping("/allowed-origins")
    public ResponseEntity<ApiResponse> updateAllowedOrigins(
            @Valid @RequestBody UpdateAllowedOriginsRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                companyService.updateAllowedOrigins(
                        SecurityUtils.getCurrentCompanyId(),
                        request.getAllowedOrigins()
                ),
                "Successfully updated company allowed origins"
        ));
    }

    @Operation(
            summary = "List unanswered questions",
            description = "Returns unanswered questions for the authenticated company, newest first."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Unanswered questions fetched"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid pagination parameters")
    })
    @GetMapping("/unanswered-questions")
    public ResponseEntity<ApiResponse<PagedResponse<UnansweredQuestionDto>>> getUnansweredQuestions(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                companyService.getUnansweredQuestions(
                        SecurityUtils.getCurrentCompanyId(),
                        page,
                        size
                ),
                "Successfully fetched unanswered questions"
        ));
    }

}
