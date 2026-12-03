package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.service.CompanyService;
import com.darla.askdocs.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.UUID;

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

}
