package com.darla.askdocs.service;

import com.darla.askdocs.dto.common.CompanyDetails;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public Company registerCompany(SignupDto signupDto) {
        Company company = Company.create(signupDto.getCompanyName(), signupDto.getUsername(), passwordEncoder.encode(signupDto.getPassword()));
        return companyRepository.save(company);
    }

    public CompanyDetails getCompanyDetails(UUID companyId) {
        Company company = companyRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new RuntimeException("Company not found with companyId: " + companyId));

        CompanyDetails companyDetails = new CompanyDetails();
        companyDetails.setCompanyId(company.getCompanyId());
        companyDetails.setCompanyName(company.getCompanyName());
        companyDetails.setUsername(company.getUsername());
        companyDetails.setPublicKey(company.getPublicKey());
        companyDetails.setAllowedOrigins(null != company.getAllowedOrigin()
                ? List.of(company.getAllowedOrigin().split(","))
                : null
        );

        return companyDetails;
    }

    public Company findByPublicKey(String publicKey) {
        return companyRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> new RuntimeException("Company not found with publicKey: " +
                        publicKey.substring(0, 4) + "************" + publicKey.substring(publicKey.length() - 4)));
    }
}
