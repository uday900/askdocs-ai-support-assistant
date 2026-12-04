package com.darla.askdocs.service;

import com.darla.askdocs.entity.Company;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final com.darla.askdocs.repository.CompanyRepository companyRepository;

    @Override
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        Company company = companyRepository.findByUsername(username)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Company not found"));

        return CompanyPrincipal.builder()
                .companyId(company.getCompanyId())
                .username(company.getUsername())
                .password(company.getPassword())
                .authorities(
                        List.of(new SimpleGrantedAuthority("ROLE_COMPANY"))
                )
                .build();
    }

}
