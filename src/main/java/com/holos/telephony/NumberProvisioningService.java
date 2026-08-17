package com.holos.telephony;

import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Provisions a real phone number for a tenant in a given TRAI series and records the fact
 * durably. This is a real, cost-incurring provider action (Exotel rents the number per month once
 * purchased) — see {@code NumberProvisioningController} for why it stays behind an explicit,
 * disabled-by-default gate rather than being reachable without deliberate configuration.
 */
@Service
public class NumberProvisioningService {

    private final ExotelPhoneNumberClient client;
    private final TenantPhoneNumberRepository repository;

    public NumberProvisioningService(ExotelPhoneNumberClient client, TenantPhoneNumberRepository repository) {
        this.client = client;
        this.repository = repository;
    }

    public TenantPhoneNumber provision(String tenantId, PhoneNumberSeries series, String friendlyName) {
        List<ExotelAvailableNumber> available = client.searchAvailable(series.getSearchPrefix());
        if (available.isEmpty()) {
            throw new NoAvailableNumberException(series);
        }

        ExotelAvailableNumber chosen = available.get(0);
        ExotelPurchasedNumber purchased = client.purchase(chosen.phoneNumber(), friendlyName);

        TenantPhoneNumber number = new TenantPhoneNumber(
                tenantId,
                purchased.phoneNumber(),
                series,
                "exotel",
                purchased.sid(),
                friendlyName
        );
        return repository.save(number);
    }

    public List<TenantPhoneNumber> listForTenant(String tenantId) {
        return repository.findByTenantIdOrderByProvisionedAtDesc(tenantId);
    }
}
