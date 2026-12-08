package com.darla.askdocs;

import com.darla.askdocs.dto.chat.SourceDto;
import com.darla.askdocs.entity.QuestionLog;
import com.darla.askdocs.exception.AskDocksException;
import com.darla.askdocs.repository.CompanyRepository;
import com.darla.askdocs.repository.DocumentRepository;
import com.darla.askdocs.repository.QuestionLogRepository;
import com.darla.askdocs.service.CompanyService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConversationServiceTest {

    @Test
    void returnsConversationMessagesForTheRequestedCompanyAndSession() {
        UUID companyId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        Instant firstTime = Instant.parse("2026-12-01T10:00:00Z");
        Instant secondTime = firstTime.plusSeconds(60);
        QuestionLog first = message(companyId, sessionId, "First question", "First answer", firstTime);
        QuestionLog second = message(companyId, sessionId, "Follow-up", "Follow-up answer", secondTime);
        second.setSources(List.of(new SourceDto("guide.pdf", 3)));

        QuestionLogRepository questions = mock(QuestionLogRepository.class);
        when(questions.findByCompanyIdAndSessionIdOrderByCreatedAtAscIdAsc(companyId, sessionId))
                .thenReturn(List.of(first, second));

        var result = service(questions).getConversation(companyId, sessionId);

        assertEquals(sessionId, result.sessionId());
        assertEquals(2, result.messages().size());
        assertEquals("First question", result.messages().get(0).question());
        assertEquals(firstTime, result.messages().get(0).createdAt());
        assertEquals("Follow-up answer", result.messages().get(1).answer());
        assertEquals(List.of(new SourceDto("guide.pdf", 3)), result.messages().get(1).sources());
        verify(questions).findByCompanyIdAndSessionIdOrderByCreatedAtAscIdAsc(companyId, sessionId);
    }

    @Test
    void returnsNotFoundWhenConversationIsNotOwnedByTheCompany() {
        UUID companyId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        QuestionLogRepository questions = mock(QuestionLogRepository.class);
        when(questions.findByCompanyIdAndSessionIdOrderByCreatedAtAscIdAsc(companyId, sessionId))
                .thenReturn(List.of());

        AskDocksException exception = assertThrows(
                AskDocksException.class,
                () -> service(questions).getConversation(companyId, sessionId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getHttpStatus());
        verify(questions).findByCompanyIdAndSessionIdOrderByCreatedAtAscIdAsc(companyId, sessionId);
    }

    private CompanyService service(QuestionLogRepository questions) {
        return new CompanyService(
                mock(CompanyRepository.class),
                questions,
                mock(DocumentRepository.class),
                mock(PasswordEncoder.class),
                Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)
        );
    }

    private QuestionLog message(
            UUID companyId,
            UUID sessionId,
            String question,
            String answer,
            Instant createdAt
    ) {
        QuestionLog message = new QuestionLog();
        message.setCompanyId(companyId);
        message.setSessionId(sessionId);
        message.setQuestion(question);
        message.setAnswer(answer);
        message.setAnswered(true);
        message.setCreatedAt(createdAt);
        return message;
    }
}
