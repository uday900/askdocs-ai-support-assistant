package com.darla.askdocs.dto;

import lombok.Data;

import java.util.List;

@Data
public class CompanyDetails {
    private String companyName;
    private String username;
    private String publicKey;
    private List<String> allowedOrigins;
}
