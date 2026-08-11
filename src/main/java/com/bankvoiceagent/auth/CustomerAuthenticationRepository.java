package com.bankvoiceagent.auth;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerAuthenticationRepository
        extends JpaRepository<CustomerAuthenticationSession, Long> {

    Optional<CustomerAuthenticationSession> findByAuthenticationId(String authenticationId);

    Optional<CustomerAuthenticationSession> findByCallSessionId(String callSessionId);
}
