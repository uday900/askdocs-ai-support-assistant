package com.darla.askdocs.company;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    Optional<Company> findByPublicKey(String publicKey);

    Optional<Company> findByUsername(String username);
}
