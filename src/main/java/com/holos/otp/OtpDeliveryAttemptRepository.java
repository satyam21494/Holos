package com.holos.otp;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpDeliveryAttemptRepository extends JpaRepository<OtpDeliveryAttempt, String> {
    List<OtpDeliveryAttempt> findByChallengeIdOrderByCreatedAtAsc(String challengeId);
}
