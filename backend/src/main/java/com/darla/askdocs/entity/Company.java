package com.darla.askdocs.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

@Entity
@Table(name = "companies")
@Getter
@Setter
@NoArgsConstructor
public class Company {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Id
    private UUID companyId;

    @Column(nullable = false, length = 150)
    private String companyName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String username;

    private String password;

    @Column(name = "public_key", nullable = false, unique = true, length = 64)
    private String publicKey;

    @Column(name = "allowed_origin")
    private String allowedOrigin;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public static Company create(String name, String email, String username, String password) {
        Company company = new Company();
        company.setCompanyId(UUID.randomUUID());
        company.setCompanyName(name);
        company.setEmail(email);
        company.setUsername(username);
        company.setPassword(password);
        company.setPublicKey(generatePublicKey());
        return company;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    private static String generatePublicKey() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return "pk_" + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}