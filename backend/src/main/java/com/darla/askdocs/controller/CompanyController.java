package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.auth.UpdatePasswordRequest;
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
    @GetMapping("/me")
    public ResponseEntity<ApiResponse> getCompanyDetails() {
        return ResponseEntity.ok(
                ApiResponse.success(
                        companyService.getCompanyDetails(SecurityUtils.getCurrentCompanyId()),
                        "Successfully fetched company details")
        );
    }

    @Operation(summary = "Get company details", description = "Fetches details of a company by its ID.")
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse> getCompanyDashboardDetails() {
        return ResponseEntity.ok(
                ApiResponse.success(
                        companyService.getCompanyDashboard(SecurityUtils.getCurrentCompanyId()),
                        "Successfully fetched company details")
        );
    }

    @Operation(
            summary = "Get company embed snippet",
            description = "Returns a ready-to-paste script tag containing the company's public key."
    )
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

    @Operation(
            summary = "Update password",
            description = "Updates the authenticated company's password after verifying its current password."
    )
    @PatchMapping("/password")
    public ResponseEntity<ApiResponse<Void>> updatePassword(
            @Valid @RequestBody UpdatePasswordRequest request
    ) {
        companyService.updatePassword(SecurityUtils.getCurrentCompanyId(), request);
        return ResponseEntity.ok(ApiResponse.success("Successfully updated password"));
    }

}
