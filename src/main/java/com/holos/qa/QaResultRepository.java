package com.holos.qa;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QaResultRepository extends JpaRepository<QaResult, Long> {

    List<QaResult> findBySessionId(String sessionId);
}
