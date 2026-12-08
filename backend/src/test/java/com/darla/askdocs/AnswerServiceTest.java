package com.darla.askdocs;

import com.darla.askdocs.dto.chat.ChatRequest;
import com.darla.askdocs.entity.QuestionLog;
import com.darla.askdocs.repository.QuestionLogRepository;
import com.darla.askdocs.service.AnswerService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AnswerServiceTest {

    @Test
    void regularAndAdminTestChatsAreLoggedWithSeparateFlagsAndHistory() {
        UUID companyId = UUID.randomUUID();
        VectorStore vectorStore = mock(VectorStore.class);
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());
        ChatClient.Builder chatClientBuilder = mock(ChatClient.Builder.class);
        when(chatClientBuilder.build()).thenReturn(mock(ChatClient.class));
        QuestionLogRepository logs = mock(QuestionLogRepository.class);
        AnswerService answers = new AnswerService(vectorStore, chatClientBuilder, logs);
        ReflectionTestUtils.setField(answers, "historyTurns", 5);

        answers.ask(companyId, new ChatRequest("Visitor question", null));
        answers.ask(companyId, new ChatRequest("Admin test question", null), true);

        ArgumentCaptor<QuestionLog> savedLogs = ArgumentCaptor.forClass(QuestionLog.class);
        verify(logs, times(2)).save(savedLogs.capture());
        assertEquals(List.of(false, true), savedLogs.getAllValues().stream()
                .map(QuestionLog::isTest)
                .toList());
        verify(logs).findByCompanyIdAndSessionIdAndTestAndAnsweredTrueAndCreatedAtAfterOrderByCreatedAtDesc(
                eq(companyId), any(UUID.class), eq(false), any(), any());
        verify(logs).findByCompanyIdAndSessionIdAndTestAndAnsweredTrueAndCreatedAtAfterOrderByCreatedAtDesc(
                eq(companyId), any(UUID.class), eq(true), any(), any());
    }
}
