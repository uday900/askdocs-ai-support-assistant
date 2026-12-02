package com.darla.askdocs.service;

import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public Company registerCompany(SignupDto signupDto) {
        return companyRepository.save(Company.create(signupDto.getCompanyName(), signupDto.getUsername(), passwordEncoder.encode(signupDto.getPassword())));
    }
}
