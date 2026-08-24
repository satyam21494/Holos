package com.holos.omnichannel;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/conversations")
public class ConversationController {

    private final UnifiedConversationService conversationService;

    public ConversationController(UnifiedConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping("/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public ConversationSummaryResponse create(
            @PathVariable String tenantId, @Valid @RequestBody ConversationSessionRequest request
    ) {
        ConversationSession created = conversationService.create(tenantId, request);
        return conversationService.summaryFor(created);
    }

    @GetMapping("/sessions")
    public List<ConversationSummaryResponse> list(
            @PathVariable String tenantId,
            @RequestParam(required = false) ConversationChannel channel,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "80") int limit
    ) {
        return conversationService.list(tenantId, channel, search, limit);
    }

    @GetMapping("/sessions/{conversationId}")
    public ConversationDetailResponse detail(@PathVariable String tenantId, @PathVariable Long conversationId) {
        try {
            return conversationService.detail(tenantId, conversationId);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PostMapping("/sessions/{conversationId}/messages")
    public ConversationMessageResponse addMessage(
            @PathVariable String tenantId,
            @PathVariable Long conversationId,
            @Valid @RequestBody ConversationMessageRequest request
    ) {
        try {
            return ConversationMessageResponse.from(conversationService.addMessage(tenantId, conversationId, request));
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }

    @PostMapping("/sessions/{conversationId}/complete")
    public ConversationSummaryResponse complete(@PathVariable String tenantId, @PathVariable Long conversationId) {
        try {
            ConversationSession session = conversationService.complete(tenantId, conversationId);
            return conversationService.summaryFor(session);
        } catch (EntityNotFoundException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, exception.getMessage());
        }
    }
}
