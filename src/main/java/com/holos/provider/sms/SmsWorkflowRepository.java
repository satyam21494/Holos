package com.holos.provider.sms;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SmsWorkflowRepository extends JpaRepository<SmsWorkflow, String> {
    List<SmsWorkflow> findByTenantIdOrderByUpdatedAtDesc(String tenantId);
    Optional<SmsWorkflow> findByTenantIdAndWorkflowId(String tenantId, String workflowId);
}
