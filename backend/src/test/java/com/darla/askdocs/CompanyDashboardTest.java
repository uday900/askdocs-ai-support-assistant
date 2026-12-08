package com.darla.askdocs;

import com.darla.askdocs.controller.CompanyController;
import com.darla.askdocs.dto.common.CompanyDashboardDto;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.entity.Document;
import com.darla.askdocs.entity.QuestionLog;
import com.darla.askdocs.enums.DocumentStatus;
import com.darla.askdocs.exception.GlobalExceptionHandler;
import com.darla.askdocs.repository.CompanyRepository;
import com.darla.askdocs.repository.DocumentRepository;
import com.darla.askdocs.repository.QuestionLogRepository;
import com.darla.askdocs.service.CompanyService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CompanyDashboardTest {

    private static final Instant NOW = Instant.parse("2026-12-04T12:00:00Z");

    @Test
    void dashboardUsesTenantIdAndReturnsEmptyDataWithoutErrors() {
        UUID companyId = UUID.randomUUID();
        Company company = company(companyId, "Company B", "Admin B", "b@example.com");

        CompanyRepository companies = mock(CompanyRepository.class);
        QuestionLogRepository questions = mock(QuestionLogRepository.class);
        DocumentRepository documents = mock(DocumentRepository.class);

        when(companies.findByCompanyId(companyId)).thenReturn(java.util.Optional.of(company));
        var metrics = mock(QuestionLogRepository.DashboardMetricsRow.class);
        when(questions.getDashboardMetrics(eq(companyId), any(), any(), eq(NOW)))
                .thenReturn(metrics);
        when(metrics.getCurrentConversations()).thenReturn(0L);
        when(metrics.getPreviousConversations()).thenReturn(0L);
        when(metrics.getCurrentQuestions()).thenReturn(0L);
        when(metrics.getPreviousQuestions()).thenReturn(0L);
        when(metrics.getCurrentAnswered()).thenReturn(0L);
        when(metrics.getPreviousAnswered()).thenReturn(0L);
        when(metrics.getCurrentAvgResponseMs()).thenReturn(null);
        when(metrics.getPreviousAvgResponseMs()).thenReturn(null);
        when(documents.findTop5ByCompanyIdOrderByCreatedAtDesc(companyId)).thenReturn(List.of());
        when(questions.findTop5ByCompanyIdAndTestFalseAndAnsweredFalseOrderByCreatedAtDesc(companyId))
                .thenReturn(List.of());

        CompanyDashboardDto dashboard = service(companies, questions, documents).getCompanyDashboard(companyId);

        assertEquals(companyId, dashboard.companyId());
        assertEquals("b@example.com", dashboard.email());
        assertEquals(0, dashboard.unreadNotifications());
        assertEquals(0, dashboard.totalDocsCount());
        assertEquals(0, dashboard.metrics().totalConversations().value());
        assertEquals(0.0, dashboard.metrics().answeredByAi().value());
        assertNull(dashboard.metrics().totalConversations().changePct());
        assertNull(dashboard.metrics().answeredByAi().changePoints());
        assertNull(dashboard.metrics().avgResponseMs().value());
        assertTrue(dashboard.latestDocuments().isEmpty());
        assertTrue(dashboard.unansweredQuestions().isEmpty());
        verify(questions).getDashboardMetrics(eq(companyId), any(), any(), eq(NOW));
    }

    @Test
    void windowsCalculateConversationAndAnsweredChangesAndIgnoreNullResponseMs() {
        UUID companyId = UUID.randomUUID();
        Company company = company(companyId, "Company A", "Admin A", "a@example.com");

        CompanyRepository companies = mock(CompanyRepository.class);
        QuestionLogRepository questions = mock(QuestionLogRepository.class);
        DocumentRepository documents = mock(DocumentRepository.class);
        when(companies.findByCompanyId(companyId)).thenReturn(java.util.Optional.of(company));

        var metrics = mock(QuestionLogRepository.DashboardMetricsRow.class);
        when(metrics.getCurrentConversations()).thenReturn(3L);
        when(metrics.getPreviousConversations()).thenReturn(0L);
        when(metrics.getCurrentQuestions()).thenReturn(10L);
        when(metrics.getPreviousQuestions()).thenReturn(0L);
        when(metrics.getCurrentAnswered()).thenReturn(7L);
        when(metrics.getPreviousAnswered()).thenReturn(0L);
        when(metrics.getCurrentAvgResponseMs()).thenReturn(1250.0);
        when(metrics.getPreviousAvgResponseMs()).thenReturn(null);
        when(questions.getDashboardMetrics(eq(companyId), any(), any(), eq(NOW))).thenReturn(metrics);

        CompanyDashboardDto dashboard = service(companies, questions, documents).getCompanyDashboard(companyId);

        assertEquals(3, dashboard.metrics().totalConversations().value());
        assertNull(dashboard.metrics().totalConversations().changePct());
        assertEquals(70.0, dashboard.metrics().answeredByAi().value());
        assertNull(dashboard.metrics().answeredByAi().changePoints());
        assertEquals(1250L, dashboard.metrics().avgResponseMs().value());
        assertNull(dashboard.metrics().avgResponseMs().changeMs());
    }

    @Test
    void latestAndUnansweredListsAreLimitedAndNewestFirstAtRepositoryLevel() {
        UUID companyId = UUID.randomUUID();
        Company company = company(companyId, "Company A", "Admin A", "a@example.com");
        CompanyRepository companies = mock(CompanyRepository.class);
        QuestionLogRepository questions = mock(QuestionLogRepository.class);
        DocumentRepository documents = mock(DocumentRepository.class);
        when(companies.findByCompanyId(companyId)).thenReturn(java.util.Optional.of(company));
        when(questions.getDashboardMetrics(eq(companyId), any(), any(), eq(NOW)))
                .thenReturn(mock(QuestionLogRepository.DashboardMetricsRow.class));

        Document newest = document(companyId, "latest.pdf", "application/pdf", NOW);
        Document older = document(companyId, "older.txt", "text/plain", NOW.minusSeconds(60));
        when(documents.findTop5ByCompanyIdOrderByCreatedAtDesc(companyId))
                .thenReturn(List.of(newest, older));

        QuestionLog unanswered = new QuestionLog();
        unanswered.setId(UUID.randomUUID());
        unanswered.setCompanyId(companyId);
        unanswered.setQuestion("Where is my refund?");
        unanswered.setCreatedAt(NOW);
        unanswered.setAnswered(false);
        when(questions.findTop5ByCompanyIdAndTestFalseAndAnsweredFalseOrderByCreatedAtDesc(companyId))
                .thenReturn(List.of(unanswered));

        CompanyDashboardDto dashboard = service(companies, questions, documents).getCompanyDashboard(companyId);

        assertEquals(2, dashboard.latestDocuments().size());
        assertEquals("PDF", dashboard.latestDocuments().get(0).type());
        assertEquals("TXT", dashboard.latestDocuments().get(1).type());
        assertEquals(1, dashboard.unansweredQuestions().size());
        assertEquals("Where is my refund?", dashboard.unansweredQuestions().get(0).question());
    }

    @Test
    void unauthenticatedCompanyRequestReturns401() {
        CompanyController controller = new CompanyController(
                mock(com.darla.askdocs.service.CompanyService.class)
        );
        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();

        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        try {
            mvc.perform(get("/api/v1/company")).andExpect(status().isUnauthorized());
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    private CompanyService service(
            CompanyRepository companies,
            QuestionLogRepository questions,
            DocumentRepository documents
    ) {
        return new CompanyService(
                companies,
                questions,
                documents,
                mock(PasswordEncoder.class),
                Clock.fixed(NOW, ZoneOffset.UTC)
        );
    }

    private static Company company(UUID id, String name, String username, String email) {
        Company company = new Company();
        company.setCompanyId(id);
        company.setCompanyName(name);
        company.setUsername(username);
        company.setEmail(email);
        company.setPublicKey("pk_test");
        return company;
    }

    private static Document document(UUID companyId, String fileName, String contentType, Instant createdAt) {
        Document document = new Document();
        document.setId(UUID.randomUUID());
        document.setCompanyId(companyId);
        document.setFileName(fileName);
        document.setContentType(contentType);
        document.setSizeBytes(100);
        document.setStatus(DocumentStatus.READY);
        document.setCreatedAt(createdAt);
        return document;
    }
}
