package com.darla.askdocs.service;

import com.darla.askdocs.dto.common.CompanyDetails;
import com.darla.askdocs.dto.common.ConversationDetailDto;
import com.darla.askdocs.dto.common.ConversationMessageDto;
import com.darla.askdocs.dto.common.ConversationSummaryDto;
import com.darla.askdocs.dto.common.PagedResponse;
import com.darla.askdocs.dto.common.UnansweredQuestionDto;
import com.darla.askdocs.dto.common.CompanyDashboardDto;
import com.darla.askdocs.dto.common.LatestDocumentDto;
import com.darla.askdocs.dto.common.UnansweredDashboardDto;
import com.darla.askdocs.dto.auth.SignupDto;
import com.darla.askdocs.dto.auth.UpdatePasswordRequest;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.entity.QuestionLog;
import com.darla.askdocs.enums.ErrorCode;
import com.darla.askdocs.enums.DocumentStatus;
import com.darla.askdocs.exception.AskDocksException;
import com.darla.askdocs.repository.CompanyRepository;
import com.darla.askdocs.repository.DocumentRepository;
import com.darla.askdocs.repository.QuestionLogRepository;
import com.darla.askdocs.repository.ConversationSummaryProjection;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import static com.darla.askdocs.enums.ErrorCode.RESOURCE_NOT_FOUND;
import static com.darla.askdocs.enums.ErrorCode.SERVICE_UNAVAILABLE;

@Service
@RequiredArgsConstructor
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final QuestionLogRepository questionLogRepository;
    private final DocumentRepository documentRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)(\\.(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)){3}$"
    );

    @Value("${askdocs.embed.script-url:http://localhost:8080/widget.js}")
    private String widgetScriptUrl;

    public Company registerCompany(SignupDto signupDto) {

        companyRepository.findByEmail(signupDto.getEmail()).ifPresent(company -> {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.DUPLICATE_ENTRY,
                    "A company with this email already exists"
            );
        });

        Company company = Company.create(
                signupDto.getCompanyName(),
                signupDto.getEmail(),
                signupDto.getUsername(),
                passwordEncoder.encode(signupDto.getPassword())
        );
        return companyRepository.save(company);
    }

    @Transactional
    public void updatePassword(UUID companyId, UpdatePasswordRequest request) {
        Company company = companyRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Company not found"
                ));

        if (!passwordEncoder.matches(request.currentPassword(), company.getPassword())) {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.INVALID_CREDENTIALS,
                    "Current password is incorrect"
            );
        }
        if (passwordEncoder.matches(request.newPassword(), company.getPassword())) {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.INVALID_PARAMETER,
                    "New password must be different from the current password"
            );
        }

        company.setPassword(passwordEncoder.encode(request.newPassword()));
        companyRepository.save(company);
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

    @Transactional(readOnly = true)
    public CompanyDashboardDto getCompanyDashboard(UUID companyId) {
        Company company = companyRepository.findByCompanyId(companyId)
                .orElseThrow(() -> new AskDocksException(
                        HttpStatus.NOT_FOUND,
                        RESOURCE_NOT_FOUND,
                        "Company not found"
                ));

        Instant now = clock.instant();
        Instant currentStart = now.minus(30, ChronoUnit.DAYS);
        Instant previousStart = now.minus(60, ChronoUnit.DAYS);

        long totalDocsCount = documentRepository.countByCompanyIdAndStatus(
                companyId,
                DocumentStatus.READY
        );
        long addedThisWeek = documentRepository.countByCompanyIdAndStatusAndCreatedAtAfter(
                companyId,
                DocumentStatus.READY,
                now.minus(7, ChronoUnit.DAYS)
        );

        var metricsRow = questionLogRepository.getDashboardMetrics(
                companyId,
                previousStart,
                currentStart,
                now
        );

        long currentConversations = valueOrZero(metricsRow.getCurrentConversations());
        long previousConversations = valueOrZero(metricsRow.getPreviousConversations());
        Double conversationChange = previousConversations == 0
                ? null
                : roundToOneDecimal(
                        (currentConversations - previousConversations) * 100.0
                                / previousConversations
                );

        long currentQuestions = valueOrZero(metricsRow.getCurrentQuestions());
        long previousQuestions = valueOrZero(metricsRow.getPreviousQuestions());
        long currentAnswered = valueOrZero(metricsRow.getCurrentAnswered());
        long previousAnswered = valueOrZero(metricsRow.getPreviousAnswered());

        double currentAnsweredRate = currentQuestions == 0
                ? 0.0
                : roundToOneDecimal(currentAnswered * 100.0 / currentQuestions);
        double previousAnsweredRate = previousQuestions == 0
                ? Double.NaN
                : previousAnswered * 100.0 / previousQuestions;
        Double answeredChange = previousQuestions == 0
                ? null
                : roundToOneDecimal(currentAnsweredRate - previousAnsweredRate);

        Long currentAvgResponseMs = metricsRow.getCurrentAvgResponseMs() == null
                ? null
                : Math.round(metricsRow.getCurrentAvgResponseMs());
        Long previousAvgResponseMs = metricsRow.getPreviousAvgResponseMs() == null
                ? null
                : Math.round(metricsRow.getPreviousAvgResponseMs());
        Long responseChange = currentAvgResponseMs == null || previousAvgResponseMs == null
                ? null
                : currentAvgResponseMs - previousAvgResponseMs;

        List<LatestDocumentDto> latestDocuments = documentRepository
                .findTop5ByCompanyIdOrderByCreatedAtDesc(companyId)
                .stream()
                .map(document -> new LatestDocumentDto(
                        document.getId(),
                        document.getFileName(),
                        documentType(document.getContentType()),
                        document.getSizeBytes(),
                        document.getStatus().name(),
                        document.getCreatedAt()
                ))
                .toList();

        List<UnansweredDashboardDto> unansweredQuestions = questionLogRepository
                .findTop5ByCompanyIdAndTestFalseAndAnsweredFalseOrderByCreatedAtDesc(companyId)
                .stream()
                .map(question -> new UnansweredDashboardDto(
                        question.getId(),
                        question.getQuestion(),
                        question.getCreatedAt()
                ))
                .toList();

        var metrics = new CompanyDashboardDto.DashboardMetrics(
                new CompanyDashboardDto.ConversationsMetric(
                        currentConversations,
                        conversationChange
                ),
                new CompanyDashboardDto.AnsweredByAiMetric(
                        currentAnsweredRate,
                        answeredChange
                ),
                new CompanyDashboardDto.AvgResponseMetric(
                        currentAvgResponseMs,
                        responseChange
                ),
                new CompanyDashboardDto.KnowledgeSourcesMetric(
                        totalDocsCount,
                        addedThisWeek
                )
        );

        return new CompanyDashboardDto(
                company.getCompanyId(),
                company.getCompanyName(),
                company.getUsername(),
                0,
                totalDocsCount,
                metrics,
                latestDocuments,
                unansweredQuestions
        );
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

        boolean hasDocuments = documentRepository.countByCompanyIdAndStatus(
                companyId,
                DocumentStatus.READY
        ) > 0;
        if (!hasDocuments && getAllowedOrigins(company).isEmpty()) {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.INVALID_PARAMETER,
                    "Upload at least one document and add an allowed origin before generating the embed script"
            );
        }

        return "<script src=\"%s\" data-key=\"%s\" async></script>"
                .formatted(escapeHtmlAttribute(widgetScriptUrl), escapeHtmlAttribute(company.getPublicKey()));
    }

    private String escapeHtmlAttribute(String value) {
        return value.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("'", "&#39;");
    }

    public List<String> updateAllowedOrigins(UUID companyId, List<String> allowedOrigins) {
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

        return companyRepository.save(company).getAllowedOrigin() == null
                ? List.of()
                : List.of(company.getAllowedOrigin().split(",")).stream()
                        .map(String::trim)
                        .filter(origin -> !origin.isEmpty())
                        .toList();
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
                .findByCompanyIdAndTestFalseAndAnsweredFalseOrderByCreatedAtDesc(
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

    @Transactional(readOnly = true)
    public PagedResponse<ConversationSummaryDto> getConversationSummaries(
            UUID companyId,
            int page,
            int size,
            LocalDate fromDate,
            LocalDate toDate,
            String search,
            Boolean allAnswered
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.INVALID_PARAMETER,
                    "Page must be zero or greater and size must be between 1 and 100"
            );
        }
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new AskDocksException(
                    HttpStatus.BAD_REQUEST,
                    ErrorCode.INVALID_PARAMETER,
                    "fromDate must be on or before toDate"
            );
        }

        String normalizedSearch = search == null ? "" : search.strip();
        Page<ConversationSummaryProjection> result = questionLogRepository.findConversationSummaries(
                companyId,
                fromDate,
                toDate,
                normalizedSearch,
                allAnswered,
                PageRequest.of(page, size)
        );
        result.getContent().forEach(summary -> {
            System.out.println("Session: " + summary.getSessionId());
            System.out.println("Answered: " + summary.getAllAnswered());
        });
        return new PagedResponse<>(
                result.getContent().stream()
                        .map(summary -> new ConversationSummaryDto(
                                summary.getSessionId(),
                                summary.getFirstQuestion(),
                                summary.getStartedAt(),
                                summary.getMessageCount(),
                                Boolean.TRUE.equals(summary.getAllAnswered())
                        ))
                        .toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public ConversationDetailDto getConversation(UUID companyId, UUID sessionId) {
        List<QuestionLog> messages = questionLogRepository
                .findByCompanyIdAndSessionIdAndTestFalseOrderByCreatedAtAscIdAsc(companyId, sessionId);
        if (messages.isEmpty()) {
            throw new AskDocksException(
                    HttpStatus.NOT_FOUND,
                    RESOURCE_NOT_FOUND,
                    "Conversation not found"
            );
        }

        return new ConversationDetailDto(
                sessionId,
                messages.stream()
                        .map(message -> new ConversationMessageDto(
                                message.getQuestion(),
                                message.getAnswer(),
                                message.isAnswered(),
                                message.getSources(),
                                message.getCreatedAt()
                        ))
                        .toList()
        );
    }

    private void validateAllowedOrigin(String origin) {
        try {
            URI uri = URI.create(origin);
            String host = uri.getHost();
            boolean validStructure = uri.isAbsolute()
                    && !uri.isOpaque()
                    && uri.getRawUserInfo() == null
                    && (uri.getRawPath() == null || uri.getRawPath().isEmpty())
                    && uri.getRawQuery() == null
                    && uri.getRawFragment() == null
                    && host != null
                    && (uri.getPort() == -1 || (uri.getPort() >= 1 && uri.getPort() <= 65535));
            boolean secureOrigin = "https".equalsIgnoreCase(uri.getScheme());
            boolean isLocalHost = host != null
                    && ("localhost".equalsIgnoreCase(host) || IPV4_PATTERN.matcher(host).matches());
            boolean localDevelopmentOrigin = "http".equalsIgnoreCase(uri.getScheme())
                    && isLocalHost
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

    private long valueOrZero(Long value) {
        return value == null ? 0 : value;
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private String documentType(String contentType) {
        if (contentType == null) {
            return "FILE";
        }
        return switch (contentType.toLowerCase(Locale.ROOT).split(";")[0].trim()) {
            case "application/pdf" -> "PDF";
            case "text/plain" -> "TXT";
            case "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document" -> "DOC";
            default -> contentType.substring(0, Math.min(contentType.length(), 32)).toUpperCase(Locale.ROOT);
        };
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
        companyDetails.setEmail(company.getEmail());
        companyDetails.setUsername(company.getUsername());
        companyDetails.setPublicKey(company.getPublicKey());
        companyDetails.setAllowedOrigin(company.getAllowedOrigin() == null
                ? List.of()
                : Arrays.stream(company.getAllowedOrigin().split(",")).toList());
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
