package com.holos.provider.sms;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SmsFraudEventRepository extends JpaRepository<SmsFraudEvent, String> { }
