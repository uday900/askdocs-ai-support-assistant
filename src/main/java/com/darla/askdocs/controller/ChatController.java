package com.darla.askdocs.controller;

import com.darla.askdocs.dto.chat.ChatRequest;
import com.darla.askdocs.dto.chat.ChatResponse;
import com.darla.askdocs.dto.common.ApiResponse;
import com.darla.askdocs.entity.Company;
import com.darla.askdocs.service.AnswerService;
import com.darla.askdocs.service.CompanyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import static com.darla.askdocs.dto.common.ApiEndpoint.CHAT;

@RestController
@RequestMapping(CHAT)
@RequiredArgsConstructor
@Tag(name = "Chat API", description = "Endpoints for chat interactions")
public class ChatController {

    private final AnswerService answers;
    private final CompanyService companyService;

    @Operation(summary = "Chat with the system", description = "Send a chat request and receive a response based on the company's documents.")
    @PostMapping
    public ResponseEntity<ApiResponse> chat(@RequestHeader("X-Public-Key") String publicKey,
                                            @Valid @RequestBody ChatRequest request) {
        Company company = companyService.findByPublicKey(publicKey);
        ChatResponse ask = answers.ask(company.getCompanyId(), request);
        return ResponseEntity.ok(ApiResponse.success(ask));
    }
}
