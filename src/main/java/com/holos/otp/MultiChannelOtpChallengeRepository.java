package com.holos.otp;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MultiChannelOtpChallengeRepository extends JpaRepository<MultiChannelOtpChallenge, String> {
    Optional<MultiChannelOtpChallenge> findByChallengeIdAndTenantId(String challengeId, String tenantId);
    long countByTenantIdAndDestinationHashAndCreatedAtAfter(String tenantId, String destinationHash, Instant after);
    long countByTenantIdAndCreatedAtAfter(String tenantId, Instant after);
}
