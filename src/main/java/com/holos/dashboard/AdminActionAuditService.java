package com.holos.dashboard;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** See {@link AdminActionLog}'s own javadoc for scope. */
@Service
public class AdminActionAuditService {

    private final AdminActionLogRepository repository;

    public AdminActionAuditService(AdminActionLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String actor, String action, String targetType, String targetId, String details) {
        repository.save(new AdminActionLog(actor, action, targetType, targetId, details));
    }

    @Transactional(readOnly = true)
    public Page<AdminActionLog> recent(Pageable pageable) {
        return repository.findAllByOrderByOccurredAtDesc(pageable);
    }
}
