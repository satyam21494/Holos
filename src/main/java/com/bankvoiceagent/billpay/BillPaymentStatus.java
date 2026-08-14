package com.bankvoiceagent.billpay;

public enum BillPaymentStatus {
    REQUESTED,
    VERIFICATION_FAILED,
    FETCHED,
    PAID,
    FAILED,
    ESCALATED
}
