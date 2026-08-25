package com.holos.telephony.stream;

import com.holos.voice.VoiceProvider;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelephonyStreamLifecycleRepository extends JpaRepository<TelephonyStreamLifecycle, Long> {

    Optional<TelephonyStreamLifecycle> findByTenantIdAndProviderAndStreamId(
            String tenantId, VoiceProvider provider, String streamId
    );

    Optional<TelephonyStreamLifecycle> findByProviderAndStreamId(VoiceProvider provider, String streamId);

    Optional<TelephonyStreamLifecycle> findTopByProviderAndSessionIdOrderByUpdatedAtDesc(
            VoiceProvider provider, String sessionId
    );

    Optional<TelephonyStreamLifecycle> findByTenantIdAndProviderEventId(
            String tenantId, String providerEventId
    );

    List<TelephonyStreamLifecycle> findByTenantIdOrderByLastEventAtDesc(String tenantId);

    List<TelephonyStreamLifecycle> findByTenantIdAndSessionIdOrderByLastEventAtDesc(
            String tenantId, String sessionId
    );
}
