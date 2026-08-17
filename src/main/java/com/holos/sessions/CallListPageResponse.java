package com.holos.sessions;

import java.util.List;
import org.springframework.data.domain.Page;

public record CallListPageResponse(
        List<CallListRowResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages
) {

    public static CallListPageResponse from(Page<CallSessionRecord> page) {
        return new CallListPageResponse(
                page.getContent().stream().map(CallListRowResponse::from).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
