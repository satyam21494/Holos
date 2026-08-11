package com.bankvoiceagent.sessions;

import com.bankvoiceagent.domain.CallSession;
import com.bankvoiceagent.domain.CallSessionSnapshot;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CallSessionPersistence {

    void saveActive(CallSession session);

    void complete(CallSession session, Instant endedAt);

    Optional<CallSession> findActive(String sessionId);

    List<CallSessionSnapshot> activeSnapshots();

    List<CallSessionSnapshot> completedSnapshots(int limit);

    static CallSessionPersistence noop() {
        return new CallSessionPersistence() {
            @Override
            public void saveActive(CallSession session) {
            }

            @Override
            public void complete(CallSession session, Instant endedAt) {
            }

            @Override
            public Optional<CallSession> findActive(String sessionId) {
                return Optional.empty();
            }

            @Override
            public List<CallSessionSnapshot> activeSnapshots() {
                return List.of();
            }

            @Override
            public List<CallSessionSnapshot> completedSnapshots(int limit) {
                return List.of();
            }
        };
    }
}
