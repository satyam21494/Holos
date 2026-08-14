package com.bankvoiceagent.billpay;

public interface BillerClient {

    BillDetails fetchBill(BillerCategory category, String consumerReference);

    String pay(BillerCategory category, String consumerReference, BillDetails bill);
}
