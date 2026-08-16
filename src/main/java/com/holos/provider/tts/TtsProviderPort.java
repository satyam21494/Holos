package com.holos.provider.tts;

import com.holos.provider.ProviderBinding;
import com.holos.tenant.market.MarketProfile;

/**
 * Resolves which text-to-speech provider a tenant's calls use. Same reasoning as
 * {@link com.holos.provider.stt.SttProviderPort}: synthesis itself runs in the Python media
 * runtime, this side only decides which provider and config to request.
 */
public interface TtsProviderPort {

    ProviderBinding resolve(String tenantId, MarketProfile market);
}
