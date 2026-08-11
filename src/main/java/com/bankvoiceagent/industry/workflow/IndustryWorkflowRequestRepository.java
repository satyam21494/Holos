package com.bankvoiceagent.industry.workflow;

import com.bankvoiceagent.industry.IndustryType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IndustryWorkflowRequestRepository extends JpaRepository<IndustryWorkflowRequestRecord, Long> {

    Optional<IndustryWorkflowRequestRecord> findByRequestIdAndTenantIdAndIndustry(
            String requestId,
            String tenantId,
            IndustryType industry
    );

    List<IndustryWorkflowRequestRecord> findByTenantIdAndIndustryOrderByCreatedAtDesc(
            String tenantId,
            IndustryType industry
    );
}
