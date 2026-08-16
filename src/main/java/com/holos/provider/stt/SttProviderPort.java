package com.holos.provider.stt;

import com.holos.provider.ProviderBinding;
import com.holos.tenant.market.MarketProfile;

/**
 * Resolves which speech-to-text provider a tenant's calls use.
 *
 * <p>Deliberately not "transcribe this audio" — under the target architecture (see
 * holos-rebuild-plan.md §4, §7) speech recognition itself runs in the Python media runtime, and the
 * Java control plane's only job is deciding <em>which</em> provider and config to hand it in
 * {@code StartSessionRequest}. Keeping that decision on this side of the gRPC boundary means it goes
 * through the same tenant/market resolution as everything else, without pulling STT libraries into
 * the control plane.
 */
public interface SttProviderPort {

    ProviderBinding resolve(String tenantId, MarketProfile market);
}
