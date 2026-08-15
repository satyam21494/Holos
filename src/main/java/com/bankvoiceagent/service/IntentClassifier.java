package com.bankvoiceagent.service;

import com.bankvoiceagent.domain.CallIntent;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class IntentClassifier {

    public CallIntent classify(String utterance) {
        return detect(utterance).intent();
    }

    public IntentDetection detect(String utterance) {
        String text = utterance == null ? "" : utterance.toLowerCase(Locale.ROOT);

        if (text.contains("human") || text.contains("agent") || text.contains("representative")
                || text.contains("to a person") || text.contains("with a person")
                || text.contains("real person") || text.contains("put me through")
                || text.contains("transfer me") || text.contains("speak to someone")
                || text.contains("somebody else")) {
            return new IntentDetection(CallIntent.HUMAN_ESCALATION, 0.98, "Customer asked for a person");
        }
        if (text.contains("fraud")
                || text.contains("unauthorized")
                || text.contains("dispute")
                || text.contains("stolen")
                || text.contains("not me")) {
            return new IntentDetection(CallIntent.FRAUD_REPORT, 0.97, "Fraud or dispute language detected");
        }
        if ((text.contains("block") || text.contains("freeze") || text.contains("lost")) && text.contains("card")) {
            return new IntentDetection(CallIntent.CARD_BLOCK, 0.94, "Card block keywords detected");
        }
        if (text.contains("balance") || text.contains("statement") || text.contains("available amount")) {
            return new IntentDetection(CallIntent.BALANCE_INQUIRY, 0.93, "Balance inquiry keywords detected");
        }
        if (text.contains("meter reading") || text.contains("submit my reading")
                || text.contains("meter number") || text.contains("give you my reading")
                || text.contains("read my meter")) {
            return new IntentDetection(CallIntent.METER_READING, 0.93, "Meter reading keywords detected");
        }
        // A report must beat a status question: "my power is out" is a report, not an enquiry.
        if (text.contains("power is out") || text.contains("no power") || text.contains("no electricity")
                || text.contains("power cut") || text.contains("supply is off") || text.contains("lost power")
                || text.contains("electricity is off") || text.contains("outage at my")) {
            return new IntentDetection(CallIntent.OUTAGE_REPORT, 0.94, "Outage report keywords detected");
        }
        if (text.contains("outage") || text.contains("when will power")
                || text.contains("power back") || text.contains("restoration")
                || text.contains("supply back")) {
            return new IntentDetection(CallIntent.OUTAGE_STATUS, 0.9, "Outage status keywords detected");
        }
        // Order matters: "what is my electricity bill" mentions a biller category and would
        // otherwise be read as a request to pay it. An enquiry wins unless the caller says pay.
        if (isBillEnquiryUtterance(text)) {
            return new IntentDetection(CallIntent.BILL_ENQUIRY, 0.92, "Bill enquiry keywords detected");
        }
        if (isBillPaymentUtterance(text)) {
            return new IntentDetection(CallIntent.BILL_PAYMENT, 0.9, "Bill payment or recharge keywords detected");
        }
        if (text.contains("loan") || text.contains("emi") || text.contains("due date") || text.contains("outstanding")) {
            return new IntentDetection(CallIntent.LOAN_STATUS, 0.92, "Loan or EMI keywords detected");
        }
        if (text.contains("branch") || text.contains("atm")) {
            return new IntentDetection(CallIntent.BRANCH_OR_ATM, 0.86, "Branch or ATM keywords detected");
        }
        return new IntentDetection(CallIntent.GENERAL_SUPPORT, 0.45, "No workflow-specific phrase matched");
    }

    private boolean isBillEnquiryUtterance(String text) {
        boolean wantsToPay = text.contains("pay") || text.contains("payment")
                || text.contains("recharge") || text.contains("autopay");
        if (wantsToPay) {
            return false;
        }
        boolean asksAboutABill = text.contains("my bill") || text.contains("bill amount")
                || text.contains("how much do i owe") || text.contains("outstanding amount")
                || text.contains("bill is high") || text.contains("bill so high")
                || text.contains("why is my bill") || text.contains("current bill")
                || text.contains("bill due") || text.contains("when is my bill");
        return asksAboutABill;
    }

    private boolean isBillPaymentUtterance(String text) {
        boolean mentionsBillerCategory = text.contains("electricity")
                || text.contains("power bill")
                || text.contains("water bill")
                || text.contains("piped gas")
                || text.contains("gas bill")
                || text.contains("cylinder")
                || text.contains("lpg")
                || text.contains("broadband")
                || text.contains("landline")
                || text.contains("fastag")
                || text.contains("dth")
                || text.contains("recharge")
                || text.contains("municipal tax")
                || text.contains("property tax")
                || text.contains("credit card bill")
                || text.contains("insurance premium")
                || text.contains("tuition")
                || text.contains("school fee")
                || text.contains("college fee")
                || text.contains("rent")
                || text.contains("loan repayment")
                || text.contains("repay my loan");
        if (!mentionsBillerCategory) {
            return false;
        }
        return text.contains("pay") || text.contains("bill") || text.contains("recharge") || text.contains("due");
    }
}
