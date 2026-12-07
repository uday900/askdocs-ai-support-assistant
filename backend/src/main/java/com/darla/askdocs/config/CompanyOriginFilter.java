package com.darla.askdocs.config;

import com.darla.askdocs.dto.common.ApiEndpoint;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.repository.CompanyRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;

@Component
@Slf4j
public class CompanyOriginFilter extends OncePerRequestFilter {

    @Value("${askdocs.base.url:http://localhost:8080}")
    private String widgetScriptUrl;

    private static final String PUBLIC_KEY_HEADER = "X-Public-Key";
    private static final String ORIGIN_HEADER = "Origin";
    private static final Set<String> ALLOWED_PREFLIGHT_HEADERS =
            Set.of("x-public-key", "content-type");

    private final CompanyRepository companyRepository;
    private final ObjectMapper objectMapper;

    public CompanyOriginFilter(CompanyRepository companyRepository, ObjectMapper objectMapper) {
        this.companyRepository = companyRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !ApiEndpoint.CHAT.equals(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String origin = request.getHeader(ORIGIN_HEADER);
        boolean preflight = isPreflight(request);
        String publicKey = request.getHeader(PUBLIC_KEY_HEADER);

        Company company = null;
        if (publicKey != null && !publicKey.isBlank()) {
            company = companyRepository.findByPublicKey(publicKey).orElse(null);
        } else if (preflight && origin != null && !origin.isBlank()) {
            // Browser preflights do not include X-Public-Key; the Origin identifies the policy to check.
            company = findCompanyForPreflight(origin);
        } else {
            reject(response, HttpStatus.UNAUTHORIZED, ErrorCode.AUTHENTICATION_REQUIRED,
                    "X-Public-Key header is required");
            return;
        }

        if (company == null) {
            HttpStatus status = preflight && (publicKey == null || publicKey.isBlank())
                    ? HttpStatus.FORBIDDEN
                    : HttpStatus.UNAUTHORIZED;
            ErrorCode errorCode = status == HttpStatus.FORBIDDEN
                    ? ErrorCode.FORBIDDEN
                    : ErrorCode.INVALID_CREDENTIALS;
            reject(response, status, errorCode,
                    status == HttpStatus.FORBIDDEN ? "Origin is not allowed" : "Invalid public key");
            return;
        }

        if (origin == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (origin.isBlank() || !isAllowedOrigin(company, origin)) {
            log.warn("Rejected chat request from unauthorized origin for company {}",
                    company.getCompanyId());
            reject(response, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN,
                    "Origin is not allowed for this company");
            return;
        }

        addCorsHeaders(response, origin);
        if (preflight) {
            if (!isAllowedPreflight(request)) {
                reject(response, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN,
                        "CORS preflight method or headers are not allowed");
                return;
            }
            response.setStatus(HttpStatus.NO_CONTENT.value());
            return;
        }

        filterChain.doFilter(request, response);
    }

    private boolean isAllowedOrigin(Company company, String origin) {
        String configuredOrigins = company.getAllowedOrigin();
        configuredOrigins = configuredOrigins + "," + widgetScriptUrl;
        if (configuredOrigins == null) {
            return false;
        }

        return Arrays.stream(configuredOrigins.split(","))
                .map(String::trim)
                .anyMatch(configuredOrigin -> sameOrigin(configuredOrigin, origin));
    }

    private Company findCompanyForPreflight(String origin) {
        try {
            String host = URI.create(origin).getHost();
            if (host == null) {
                return null;
            }
            return companyRepository.findByAllowedOriginContainingIgnoreCase(host).stream()
                    .filter(company -> isAllowedOrigin(company, origin))
                    .findFirst()
                    .orElse(null);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private boolean sameOrigin(String configuredOrigin, String requestOrigin) {
        try {
            URI configured = URI.create(configuredOrigin);
            URI requested = URI.create(requestOrigin);
            return configured.isAbsolute()
                    && requested.isAbsolute()
                    && configured.getRawUserInfo() == null
                    && requested.getRawUserInfo() == null
                    && (configured.getRawPath() == null || configured.getRawPath().isEmpty())
                    && (requested.getRawPath() == null || requested.getRawPath().isEmpty())
                    && configured.getRawQuery() == null
                    && requested.getRawQuery() == null
                    && configured.getRawFragment() == null
                    && requested.getRawFragment() == null
                    && configured.getScheme().equalsIgnoreCase(requested.getScheme())
                    && configured.getHost() != null
                    && configured.getHost().equalsIgnoreCase(requested.getHost())
                    && effectivePort(configured) == effectivePort(requested);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private int effectivePort(URI uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        return switch (uri.getScheme().toLowerCase(Locale.ROOT)) {
            case "https" -> 443;
            case "http" -> 80;
            default -> -1;
        };
    }

    private boolean isPreflight(HttpServletRequest request) {
        return "OPTIONS".equalsIgnoreCase(request.getMethod())
                && request.getHeader("Access-Control-Request-Method") != null;
    }

    private boolean isAllowedPreflight(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getHeader("Access-Control-Request-Method"))) {
            return false;
        }

        String requestedHeaders = request.getHeader("Access-Control-Request-Headers");
        if (requestedHeaders == null || requestedHeaders.isBlank()) {
            return true;
        }

        return Arrays.stream(requestedHeaders.split(","))
                .map(header -> header.trim().toLowerCase(Locale.ROOT))
                .allMatch(ALLOWED_PREFLIGHT_HEADERS::contains);
    }

    private void addCorsHeaders(HttpServletResponse response, String origin) {
        response.setHeader("Access-Control-Allow-Origin", origin);
        response.addHeader("Vary", ORIGIN_HEADER);
        response.addHeader("Vary", "Access-Control-Request-Method");
        response.addHeader("Vary", "Access-Control-Request-Headers");
        response.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "X-Public-Key, Content-Type");
        response.setHeader("Access-Control-Max-Age", "3600");
    }

    private void reject(
            HttpServletResponse response,
            HttpStatus status,
            ErrorCode errorCode,
            String message
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), ApiResponse.error(errorCode, message));
    }
}
