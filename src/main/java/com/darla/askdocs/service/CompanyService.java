package com.darla.askdocs.service;

import com.darla.askdocs.dto.CompanyDetails;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public Company registerCompany(SignupDto signupDto) {
        return companyRepository.save(Company.create(signupDto.getCompanyName(), signupDto.getUsername(), passwordEncoder.encode(signupDto.getPassword())));
    }

    public CompanyDetails getCompanyDetails(String username) {
        Company company = companyRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Company not found with username: " + username));

        CompanyDetails companyDetails = new CompanyDetails();
        companyDetails.setCompanyName(company.getCompanyName());
        companyDetails.setUsername(company.getUsername());
        companyDetails.setPublicKey(company.getPublicKey());
        companyDetails.setAllowedOrigins(null != company.getAllowedOrigin()
                ? List.of(company.getAllowedOrigin().split(","))
                : null
        );

        return companyDetails;
    }
}
