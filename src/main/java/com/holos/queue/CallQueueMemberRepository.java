package com.holos.queue;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CallQueueMemberRepository extends JpaRepository<CallQueueMember, Long> {
    List<CallQueueMember> findByTenantIdAndQueueId(String tenantId, String queueId);
}
