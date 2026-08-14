package com.bankvoiceagent.conversation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Guards the runtime against the two things telephony providers reliably do: deliver the same event
 * more than once, and deliver events out of order after a reconnect.
 *
 * <p>A repeat of a provider event id is dropped. An event whose sequence is at or below the highest
 * already processed for that session is also dropped, so a replayed burst after a reconnect cannot
 * walk conversation state backwards.
 *
 * <p>Bounded per session so a long call cannot grow this without limit; the window is far larger
 * than any realistic provider replay burst.
 */
@Component
public class ConversationEventDeduplicator {

    private static final int SEEN_IDS_PER_SESSION = 512;

    private final Map<String, SessionWindow> windows = new ConcurrentHashMap<>();

    /**
     * @return true when the event is new and in order, and should be processed
     */
    public boolean shouldProcess(ConversationEvent event) {
        SessionWindow window = windows.computeIfAbsent(event.sessionId(), ignored -> new SessionWindow());
        synchronized (window) {
            String providerEventId = event.providerEventId();
            if (providerEventId != null && !providerEventId.isBlank()
                    && !window.seenProviderIds.add(providerEventId)) {
                return false;
            }
            if (event.sequence() <= window.highestSequence) {
                return false;
            }
            window.highestSequence = event.sequence();
            return true;
        }
    }

    public void release(String sessionId) {
        windows.remove(sessionId);
    }

    private static final class SessionWindow {
        private long highestSequence = -1;
        private final Set<String> seenProviderIds = Collections.newSetFromMap(
                new LinkedHashMap<>(16, 0.75f, false) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                        return size() > SEEN_IDS_PER_SESSION;
                    }
                }
        );
    }
}
