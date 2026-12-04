package com.darla.askdocs.repository;

import com.darla.askdocs.entity.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

    Optional<Company> findByPublicKey(String publicKey);

    Optional<Company> findByCompanyId(UUID companyId);

    Optional<Company> findByEmail(String email);

    Optional<Company> findByUsername(String username);

    List<Company> findByAllowedOriginContainingIgnoreCase(String host);
}
