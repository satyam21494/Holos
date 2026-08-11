package com.bankvoiceagent.card;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/card-block-requests")
public class CardBlockController {

    private final CardBlockWorkflowService cardBlockWorkflowService;

    public CardBlockController(CardBlockWorkflowService cardBlockWorkflowService) {
        this.cardBlockWorkflowService = cardBlockWorkflowService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardBlockResponse blockCard(@Valid @RequestBody CardBlockRequest request) {
        return cardBlockWorkflowService.blockCard(request);
    }

    @GetMapping("/{caseId}")
    public CardBlockResponse getCase(@PathVariable String caseId) {
        return cardBlockWorkflowService.getCase(caseId);
    }
}
