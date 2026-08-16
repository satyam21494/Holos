package com.holos.postcall;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostCallAnalysisResultRepository extends JpaRepository<PostCallAnalysisResult, Long> {

    List<PostCallAnalysisResult> findBySessionId(String sessionId);
}
