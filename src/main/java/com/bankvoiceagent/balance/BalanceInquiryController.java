package com.bankvoiceagent.balance;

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
@RequestMapping("/api/v1/balance-inquiries")
public class BalanceInquiryController {

    private final BalanceInquiryWorkflowService workflowService;

    public BalanceInquiryController(BalanceInquiryWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BalanceInquiryResponse inquire(@Valid @RequestBody BalanceInquiryRequest request) {
        return workflowService.inquire(request);
    }

    @GetMapping("/{inquiryId}")
    public BalanceInquiryResponse getInquiry(@PathVariable String inquiryId) {
        return workflowService.getInquiry(inquiryId);
    }
}
