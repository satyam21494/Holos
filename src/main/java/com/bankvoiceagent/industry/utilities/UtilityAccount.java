package com.bankvoiceagent.industry.utilities;

/**
 * @param serviceAddressReference opaque service-point id, not a postal address
 */
public record UtilityAccount(
        String customerReference,
        String accountNumberMasked,
        String meterId,
        String serviceAddressReference,
        boolean active
) {
}
