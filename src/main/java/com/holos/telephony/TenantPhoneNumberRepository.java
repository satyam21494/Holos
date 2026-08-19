package com.holos.telephony;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantPhoneNumberRepository extends JpaRepository<TenantPhoneNumber, Long> {

    List<TenantPhoneNumber> findByTenantIdOrderByProvisionedAtDesc(String tenantId);

    /** Keyed by the dialed number itself -- how an inbound call resolves which tenant/agent owns
     * the number it was placed to. See {@link InboundCallRoutingService}. */
    Optional<TenantPhoneNumber> findByPhoneNumber(String phoneNumber);

    /** Same natural-key discipline as {@code AgentDefinitionRepository.findByAgentIdAndTenantId}: a
     * number belonging to another tenant and one that never existed are indistinguishable here. */
    Optional<TenantPhoneNumber> findByIdAndTenantId(Long id, String tenantId);
}
