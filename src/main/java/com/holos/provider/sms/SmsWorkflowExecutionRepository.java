package com.holos.provider.sms;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SmsWorkflowExecutionRepository extends JpaRepository<SmsWorkflowExecution, String> {
    List<SmsWorkflowExecution> findByTenantIdAndWorkflowIdOrderByCreatedAtDesc(String tenantId, String workflowId);
}
