package com.holos.otp;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpFraudEventRepository extends JpaRepository<OtpFraudEvent, String> { }
