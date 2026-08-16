package com.holos.postcall;

import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PostCallAnalysisDeliveryRepository extends JpaRepository<PostCallAnalysisDelivery, Long> {

    List<PostCallAnalysisDelivery> findByResultId(String resultId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select delivery from PostCallAnalysisDelivery delivery where delivery.status = :status "
            + "order by delivery.createdAt asc")
    List<PostCallAnalysisDelivery> lockBatchByStatus(PostCallAnalysisDeliveryStatus status, Pageable pageable);
}
