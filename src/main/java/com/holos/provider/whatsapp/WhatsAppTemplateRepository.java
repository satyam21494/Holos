package com.holos.provider.whatsapp;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WhatsAppTemplateRepository extends JpaRepository<WhatsAppTemplate, String> {
    List<WhatsAppTemplate> findByTenantIdOrderByUpdatedAtDesc(String tenantId);
    Optional<WhatsAppTemplate> findByTenantIdAndTemplateId(String tenantId, String templateId);
    Optional<WhatsAppTemplate> findByTenantIdAndNameAndLanguage(String tenantId, String name, String language);
}
