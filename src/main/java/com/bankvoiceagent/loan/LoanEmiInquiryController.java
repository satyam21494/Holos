package com.bankvoiceagent.loan;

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
@RequestMapping("/api/v1/loan-emi-inquiries")
public class LoanEmiInquiryController {

    private final LoanEmiInquiryWorkflowService workflowService;

    public LoanEmiInquiryController(LoanEmiInquiryWorkflowService workflowService) {
        this.workflowService = workflowService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoanEmiInquiryResponse inquire(@Valid @RequestBody LoanEmiInquiryRequest request) {
        return workflowService.inquire(request);
    }

    @GetMapping("/{inquiryId}")
    public LoanEmiInquiryResponse getInquiry(@PathVariable String inquiryId) {
        return workflowService.getInquiry(inquiryId);
    }
}
