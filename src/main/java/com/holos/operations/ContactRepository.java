package com.holos.operations;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactRepository extends JpaRepository<Contact, Long> {
    List<Contact> findByTenantIdOrderByUpdatedAtDesc(String tenantId);
    List<Contact> findByTenantIdAndConsentStatus(String tenantId, ContactConsentStatus status);
    Optional<Contact> findByTenantIdAndContactId(String tenantId, String contactId);
    Optional<Contact> findByTenantIdAndPhoneNumber(String tenantId, String phoneNumber);
}
