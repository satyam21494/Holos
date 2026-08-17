package com.holos.flagging;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CallFlagPolicyRepository extends JpaRepository<CallFlagPolicy, Long> {

    Optional<CallFlagPolicy> findByTenantId(String tenantId);
}
