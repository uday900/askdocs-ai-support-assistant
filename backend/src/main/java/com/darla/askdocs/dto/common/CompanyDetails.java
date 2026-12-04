package com.darla.askdocs.dto.common;

import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
public class CompanyDetails {
    private UUID companyId;
    private String companyName;
    private String email;
    private String username;
    private String publicKey;
    private List<String> allowedOrigins;
}
