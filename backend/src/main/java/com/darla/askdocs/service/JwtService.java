package com.darla.askdocs.service;

import com.darla.askdocs.dto.common.AppConstants;
import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.exception.AskDocksException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
public class JwtService {

    @Value("${jwt.secret-key}")
    private String secretKey;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(UserDetails userDetails) {

        CompanyPrincipal principal = (CompanyPrincipal) userDetails;

        return Jwts
                .builder()
                .claims(Map.of(
                        "companyId", principal.getCompanyId().toString(),
                        "roles", principal.getAuthorities().stream()
                                .map(GrantedAuthority::getAuthority)
                                .toList(),
                        "email", principal.getEmail(),
                        "username", principal.getAdminUsername()
                ))
                .subject(principal.getCompanyId().toString())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsTFunction) {
        Claims payload = Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
        return claimsTFunction.apply(payload);
    }

    public boolean isTokenNotExpired(String token) {
        return !extractClaim(token, Claims::getExpiration).before(new Date());
    }

    public String getTokenCode(String authHeader) {
        if (authHeader != null && authHeader.startsWith(AppConstants.BEARER_PREFIX)) {
            return authHeader.substring(7);
        }
        throw new AskDocksException(
                HttpStatus.UNAUTHORIZED,
                ErrorCode.AUTHENTICATION_REQUIRED,
                "Invalid Authorization header"
        );
    }

    public String extractUsername(String jwt) {
        return extractClaim(jwt, Claims::getSubject);
    }

    public List<SimpleGrantedAuthority> extractAuthorities(String jwt) {
        Claims claims = Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(jwt).getPayload();
        List<String> roles = claims.get("roles", List.class);
        return roles.stream()
                .map(SimpleGrantedAuthority::new)
                .toList();
    }
}
