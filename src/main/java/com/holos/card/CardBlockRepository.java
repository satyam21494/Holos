package com.holos.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CardBlockRepository extends JpaRepository<CardBlockCase, Long> {

    Optional<CardBlockCase> findByCaseId(String caseId);

    Optional<CardBlockCase> findByCaseIdAndTenantId(String caseId, String tenantId);

    List<CardBlockCase> findByTenantIdOrderByCreatedAtDesc(String tenantId, Pageable pageable);

    long countByTenantId(String tenantId);

    /** Admin-dashboard search: every filter is optional (the {@code :param is null or ...} shape
     * {@code OutboxEventRepository}'s admin search query also uses), so this one query serves the
     * plain "give me a page" case and every filtered case without a wall of derived-method
     * overloads. */
    @Query("select c from CardBlockCase c where "
            + "(:tenantId is null or c.tenantId = :tenantId) and "
            + "(:status is null or c.status = :status) "
            + "order by c.createdAt desc")
    Page<CardBlockCase> search(
            @Param("tenantId") String tenantId, @Param("status") CardBlockStatus status, Pageable pageable);
}
