package com.darla.askdocs.controller;

import com.darla.askdocs.dto.chat.ChatRequest;
import com.darla.askdocs.dto.chat.ChatResponse;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.dto.common.ConversationDetailDto;
import com.darla.askdocs.dto.common.ConversationSummaryDto;
import com.darla.askdocs.dto.common.PagedResponse;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.service.AnswerService;
import com.darla.askdocs.service.CompanyService;
import com.darla.askdocs.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

import static com.darla.askdocs.dto.common.ApiEndpoint.*;

@RestController
@RequestMapping(CHAT)
@RequiredArgsConstructor
@Tag(name = "Chat API", description = "Endpoints for chat interactions")
public class ChatController {

    private final AnswerService answers;
    private final CompanyService companyService;

    @Operation(summary = "Chat with the system", description = "Send a chat request and receive a response based on the company's documents.")
    @PostMapping(SEND_MESSAGE)
    public ResponseEntity<ApiResponse> chat(@RequestHeader("X-Public-Key") String publicKey,
                                            @Valid @RequestBody ChatRequest request) {
        Company company = companyService.findByPublicKey(publicKey);
        ChatResponse ask = answers.ask(company.getCompanyId(), request);
        return ResponseEntity.ok(ApiResponse.success(ask));
    }

    @Operation(
            summary = "Test the assistant",
            description = "Send a test chat request as the authenticated company. Test messages are excluded from dashboard metrics and conversation lists."
    )
    @PostMapping(TEST_MESSAGE)
    public ResponseEntity<ApiResponse<ChatResponse>> testChat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = answers.ask(SecurityUtils.getCurrentCompanyId(), request, true);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(
            summary = "List conversations",
            description = "Returns paginated conversation summaries for the authenticated company. "
                    + "Set answered=true for fully answered sessions, false for sessions needing attention, "
                    + "or omit it to include all sessions."
    )
    @GetMapping(CONVERSATION)
    public ResponseEntity<ApiResponse<PagedResponse<ConversationSummaryDto>>> getConversations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean allAnswered
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                companyService.getConversationSummaries(
                        SecurityUtils.getCurrentCompanyId(),
                        page,
                        size,
                        fromDate,
                        toDate,
                        search,
                        allAnswered
                ),
                "Successfully fetched conversations"
        ));
    }

    @Operation(
            summary = "Get a conversation",
            description = "Returns all messages in a conversation owned by the authenticated company."
    )
    @GetMapping(CONVERSATION + "/{sessionId}")
    public ResponseEntity<ApiResponse<ConversationDetailDto>> getConversation(
            @PathVariable UUID sessionId
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                companyService.getConversation(SecurityUtils.getCurrentCompanyId(), sessionId),
                "Successfully fetched conversation"
        ));
    }
}
