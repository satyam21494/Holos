package com.bankvoiceagent.billpay;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class MockBillerClient implements BillerClient {

    private static final Map<BillerCategory, String> BILLER_NAMES = Map.ofEntries(
            Map.entry(BillerCategory.ELECTRICITY, "State Electricity Board"),
            Map.entry(BillerCategory.WATER, "Municipal Water Utility"),
            Map.entry(BillerCategory.PIPED_GAS, "City Piped Gas"),
            Map.entry(BillerCategory.LPG_CYLINDER, "LPG Gas Agency"),
            Map.entry(BillerCategory.BROADBAND_LANDLINE, "Broadband & Landline Provider"),
            Map.entry(BillerCategory.FASTAG, "FASTag Issuer Bank"),
            Map.entry(BillerCategory.DTH_SUBSCRIPTION, "DTH & Streaming Provider"),
            Map.entry(BillerCategory.MOBILE_RECHARGE, "Mobile Network Operator"),
            Map.entry(BillerCategory.MUNICIPAL_TAX, "Municipal Corporation"),
            Map.entry(BillerCategory.CREDIT_CARD_BILL, "Credit Card Issuer"),
            Map.entry(BillerCategory.INSURANCE_PREMIUM, "Insurance Provider"),
            Map.entry(BillerCategory.EDUCATION_FEE, "Education Institution"),
            Map.entry(BillerCategory.RENT, "Property Manager"),
            Map.entry(BillerCategory.LOAN_REPAYMENT, "Loan Servicer")
    );

    private static final Map<BillerCategory, BigDecimal> BASE_AMOUNTS = Map.ofEntries(
            Map.entry(BillerCategory.ELECTRICITY, new BigDecimal("1240.00")),
            Map.entry(BillerCategory.WATER, new BigDecimal("380.00")),
            Map.entry(BillerCategory.PIPED_GAS, new BigDecimal("610.00")),
            Map.entry(BillerCategory.LPG_CYLINDER, new BigDecimal("905.00")),
            Map.entry(BillerCategory.BROADBAND_LANDLINE, new BigDecimal("799.00")),
            Map.entry(BillerCategory.FASTAG, new BigDecimal("500.00")),
            Map.entry(BillerCategory.DTH_SUBSCRIPTION, new BigDecimal("349.00")),
            Map.entry(BillerCategory.MOBILE_RECHARGE, new BigDecimal("299.00")),
            Map.entry(BillerCategory.MUNICIPAL_TAX, new BigDecimal("4500.00")),
            Map.entry(BillerCategory.CREDIT_CARD_BILL, new BigDecimal("15230.00")),
            Map.entry(BillerCategory.INSURANCE_PREMIUM, new BigDecimal("2100.00")),
            Map.entry(BillerCategory.EDUCATION_FEE, new BigDecimal("18000.00")),
            Map.entry(BillerCategory.RENT, new BigDecimal("25000.00")),
            Map.entry(BillerCategory.LOAN_REPAYMENT, new BigDecimal("6200.00"))
    );

    @Override
    public BillDetails fetchBill(BillerCategory category, String consumerReference) {
        String billerName = BILLER_NAMES.getOrDefault(category, category.name().toLowerCase(Locale.ROOT));
        BigDecimal amount = BASE_AMOUNTS.getOrDefault(category, new BigDecimal("500.00"));
        return new BillDetails(billerName, amount, "INR", LocalDate.now().plusDays(7));
    }

    @Override
    public String pay(BillerCategory category, String consumerReference, BillDetails bill) {
        return "txn_" + UUID.randomUUID();
    }
}
