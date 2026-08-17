package com.holos.telephony;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantPhoneNumberRepository extends JpaRepository<TenantPhoneNumber, Long> {

    List<TenantPhoneNumber> findByTenantIdOrderByProvisionedAtDesc(String tenantId);
}
