package com.bankvoiceagent.billpay;

import java.util.Locale;

public enum BillerCategory {
    ELECTRICITY,
    WATER,
    PIPED_GAS,
    LPG_CYLINDER,
    BROADBAND_LANDLINE,
    FASTAG,
    DTH_SUBSCRIPTION,
    MOBILE_RECHARGE,
    MUNICIPAL_TAX,
    CREDIT_CARD_BILL,
    INSURANCE_PREMIUM,
    EDUCATION_FEE,
    RENT,
    LOAN_REPAYMENT;

    public static BillerCategory from(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("category is required");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (BillerCategory category : values()) {
            if (category.name().equals(normalized)) {
                return category;
            }
        }
        throw new IllegalArgumentException("Unsupported biller category: " + value);
    }
}
