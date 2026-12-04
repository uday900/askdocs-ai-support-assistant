package com.darla.askdocs.service;

import com.darla.askdocs.dto.common.CompanyDetails;
import com.darla.askdocs.dto.common.PagedResponse;
import com.darla.askdocs.dto.common.UnansweredQuestionDto;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.entity.QuestionLog;
import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.exception.AskDocksException;
import com.darla.askdocs.repository.CompanyRepository;
import com.darla.askdocs.repository.QuestionLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.net.URI;
import java.util.List;
import java.util.UUID;

import static com.darla.askdocs.enums.ErrorCode.RESOURCE_NOT_FOUND;
import static com.darla.askdocs.enums.ErrorCode.SERVICE_UNAVAILABLE;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final QuestionLogRepository questionLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${askdocs.embed.script-url:http://localhost:8080/widget.js}")
    private String widgetScriptUrl;

    public Company registerCompany(SignupDto signupDto) {
        Company company = Company.create(signupDto.getCompanyName(), signupDto.getUsername(), passwordEncoder.encode(signupDto.getPassword()));
        return companyRepository.save(company);
    }

    public CompanyDetails getCompanyDetails(UUID companyId) {
        Company company = companyRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Company not found"
                ));

        return toCompanyDetails(company);
    }

    public String getEmbedSnippet(UUID companyId) {
        if (widgetScriptUrl == null || widgetScriptUrl.isBlank()) {
            throw new AskDocksException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    SERVICE_UNAVAILABLE,
                    "The widget script URL is not configured"
            );
        }

        Company company = companyRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Company not found"
                ));

        return "<script src=\"%s\" data-public-key=\"%s\" async></script>"
                .formatted(escapeHtmlAttribute(widgetScriptUrl), escapeHtmlAttribute(company.getPublicKey()));
    }

    private String escapeHtmlAttribute(String value) {
        return value.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("'", "&#39;");
    }

    public CompanyDetails updateAllowedOrigins(UUID companyId, List<String> allowedOrigins) {
        Company company = companyRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Company not found"
                ));

        List<String> normalizedOrigins = allowedOrigins.stream()
                .map(String::trim)
                .distinct()
                .toList();
        normalizedOrigins.forEach(this::validateAllowedOrigin);
        company.setAllowedOrigin(normalizedOrigins.isEmpty()
                ? null
                : String.join(",", normalizedOrigins));

        return toCompanyDetails(companyRepository.save(company));
    }

    public PagedResponse<UnansweredQuestionDto> getUnansweredQuestions(
            UUID companyId,
            int page,
            int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.INVALID_PARAMETER,
                    "Page must be zero or greater and size must be between 1 and 100"
            );
        }

        Page<QuestionLog> result = questionLogRepository
                .findByCompanyIdAndAnsweredFalseOrderByCreatedAtDesc(
                        companyId,
                        PageRequest.of(page, size)
                );
        return new PagedResponse<>(
                result.getContent().stream()
                        .map(question -> new UnansweredQuestionDto(
                                question.getQuestion(),
                                question.getCreatedAt()
                        ))
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    private void validateAllowedOrigin(String origin) {
        try {
            URI uri = URI.create(origin);
            boolean validStructure = uri.isAbsolute()
                    && !uri.isOpaque()
                    && uri.getRawUserInfo() == null
                    && (uri.getRawPath() == null || uri.getRawPath().isEmpty())
                    && uri.getRawQuery() == null
                    && uri.getRawFragment() == null
                    && uri.getHost() != null
                    && (uri.getPort() == -1 || uri.getPort() >= 1 && uri.getPort() <= 65535);
            boolean secureOrigin = "https".equalsIgnoreCase(uri.getScheme());
            boolean localDevelopmentOrigin = "http".equalsIgnoreCase(uri.getScheme())
                    && "localhost".equalsIgnoreCase(uri.getHost())
                    && uri.getPort() >= 1;

            if (!validStructure || !(secureOrigin || localDevelopmentOrigin)) {
                throw invalidOrigin(origin);
            }
        } catch (IllegalArgumentException ex) {
            throw invalidOrigin(origin);
        }
    }

    private AskDocksException invalidOrigin(String origin) {
        return new AskDocksException(
                HttpStatus.BAD_REQUEST,
                ErrorCode.INVALID_PARAMETER,
                "Invalid allowed origin: " + origin
                        + ". Use an HTTPS origin without a path, or http://localhost:<port> for development."
        );
    }

    private List<String> getAllowedOrigins(Company company) {
        if (company.getAllowedOrigin() == null || company.getAllowedOrigin().isBlank()) {
            return List.of();
        }

        return List.of(company.getAllowedOrigin().split(",")).stream()
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }

    private CompanyDetails toCompanyDetails(Company company) {
        CompanyDetails companyDetails = new CompanyDetails();
        companyDetails.setCompanyId(company.getCompanyId());
        companyDetails.setCompanyName(company.getCompanyName());
        companyDetails.setUsername(company.getUsername());
        companyDetails.setPublicKey(company.getPublicKey());
        companyDetails.setAllowedOrigins(getAllowedOrigins(company));
        return companyDetails;
    }

    public Company findByPublicKey(String publicKey) {
        return companyRepository.findByPublicKey(publicKey)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Company not found"
                ));
    }
}
