package com.holos.operations;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ContactSegmentMemberRepository extends JpaRepository<ContactSegmentMember, ContactSegmentMemberId> {
    boolean existsBySegmentIdAndContactId(Long segmentId, Long contactId);
}
