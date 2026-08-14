package com.bankvoiceagent.billpay;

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

@RestController
@RequestMapping("/api/v1/bill-payments")
public class BillPaymentController {

    private final BillPaymentWorkflowService billPaymentWorkflowService;

    public BillPaymentController(BillPaymentWorkflowService billPaymentWorkflowService) {
        this.billPaymentWorkflowService = billPaymentWorkflowService;
    }

    @PostMapping("/fetch")
    @ResponseStatus(HttpStatus.CREATED)
    public BillPaymentResponse fetchBill(@Valid @RequestBody BillPaymentRequest request) {
        return billPaymentWorkflowService.fetchBill(request);
    }

    @PostMapping("/pay")
    @ResponseStatus(HttpStatus.CREATED)
    public BillPaymentResponse payBill(@Valid @RequestBody BillPaymentRequest request) {
        return billPaymentWorkflowService.payBill(request);
    }

    @GetMapping("/{caseId}")
    public BillPaymentResponse getCase(@PathVariable String caseId) {
        return billPaymentWorkflowService.getCase(caseId);
    }

    @GetMapping
    public List<BillPaymentResponse> listByCustomer(@RequestParam String customerId) {
        return billPaymentWorkflowService.listByCustomer(customerId);
    }
}
