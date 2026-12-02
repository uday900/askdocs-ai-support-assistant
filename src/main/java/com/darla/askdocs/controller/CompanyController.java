package com.darla.askdocs.controller;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.service.CompanyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping(ApiEndpoint.COMPANY)
public class CompanyController {

    private final CompanyService companyService;

    @GetMapping
    public ResponseEntity<ApiResponse> getCompanyDetails(@RequestParam String username) {
        return ResponseEntity.ok(
                ApiResponse.success(companyService.getCompanyDetails(username), "Successfully fetched company details")
        );
    }

}
