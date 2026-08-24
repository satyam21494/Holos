package com.holos.operations;

import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactSegmentRepository extends JpaRepository<ContactSegment, Long> {
    List<ContactSegment> findByTenantIdOrderByNameAsc(String tenantId);
    Optional<ContactSegment> findByTenantIdAndSegmentId(String tenantId, String segmentId);
}
