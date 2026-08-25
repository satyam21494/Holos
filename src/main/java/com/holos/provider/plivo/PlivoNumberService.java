package com.holos.provider.plivo;

import com.holos.config.AgentProperties;
import com.holos.provider.telephony.ResolvedPlivoCredentials;
import com.holos.provider.telephony.TenantTelephonyCredentialResolver;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlivoNumberService {
    private final PlivoPhoneNumberClient client;
    private final TenantTelephonyCredentialResolver credentials;
    private final PlivoManagedNumberRepository repository;
    private final AgentProperties properties;

    public PlivoNumberService(PlivoPhoneNumberClient client, TenantTelephonyCredentialResolver credentials,
                              PlivoManagedNumberRepository repository, AgentProperties properties) {
        this.client = client; this.credentials = credentials; this.repository = repository; this.properties = properties;
    }

    public List<PlivoAvailableNumber> search(String tenantId, PlivoNumberSearchRequest request) {
        return client.search(creds(tenantId), request);
    }

    @Transactional
    public PlivoManagedNumber purchase(String tenantId, String number, PlivoNumberType type, String countryIso,
                                      String alias, String appId) {
        if (!properties.getVoice().getPlivo().isAllowPurchases()) throw new IllegalStateException("Plivo number purchases are disabled.");
        PlivoPurchasedNumber purchased = client.purchase(creds(tenantId), number, alias, appId);
        return repository.save(new PlivoManagedNumber(tenantId, number, type, countryIso, alias, purchased.providerReference()));
    }

    @Transactional
    public void release(String tenantId, Long id) {
        if (!properties.getVoice().getPlivo().isAllowReleases()) throw new IllegalStateException("Plivo number releases are disabled.");
        PlivoManagedNumber number = repository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new IllegalArgumentException("Plivo number was not found for this tenant."));
        if (number.getStatus() == PlivoManagedNumberStatus.RELEASED) return;
        client.release(creds(tenantId), number.getPhoneNumber());
        number.release();
    }

    public List<PlivoManagedNumber> owned(String tenantId) { return repository.findByTenantIdOrderByProvisionedAtDesc(tenantId); }

    private PlivoCredentials creds(String tenantId) {
        ResolvedPlivoCredentials resolved = credentials.plivoFor(tenantId);
        return PlivoCredentials.from(resolved);
    }
}
