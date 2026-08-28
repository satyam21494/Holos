package com.holos.models;

import static com.holos.models.ModelCategory.SPEECH_TO_SPEECH;
import static com.holos.models.ModelCategory.TEXT_LLM;
import static com.holos.models.ModelIntegrationStatus.LIVE;
import static com.holos.models.ModelIntegrationStatus.PLANNED;
import static com.holos.models.ModelProviderName.ANTHROPIC;
import static com.holos.models.ModelProviderName.GOOGLE;
import static com.holos.models.ModelProviderName.OPENAI;

import com.holos.tenant.market.MarketProfile;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * A static, hand-maintained catalog, not a live pricing feed — every figure here was sourced once
 * (August 2026) from a named, real source at write time and will drift as providers change prices;
 * see each entry's {@code notes} for its source and re-check before trusting an old build of this
 * class for a real quote. This mirrors how {@code GupshupProperties}/{@code RazorpayProperties}
 * hold config that is real-but-changes-out-of-band, except pricing has no vendor API to read it
 * back from, so a person has to update it here when a provider changes theirs.
 *
 * <p>Deliberately does <b>not</b> try to be Holos's full universe of "any model a tenant could
 * type into {@code AgentVoiceConfig.llmModel}" — that field takes any non-blank string with no
 * catalog behind it today. This lists a representative flagship + budget tier per major provider
 * (OpenAI, Anthropic, Google), the same shape a Retell/Vapi-style pricing page shows, not an
 * exhaustive mirror of each vendor's full model lineup.
 */
@Service
public class ModelCatalogService {

    private static final String OPENAI_REALTIME_SOURCE =
            "OpenAI's own Realtime API pricing (developers.openai.com/api/docs/pricing, read Aug 2026): "
                    + "$32/$64 per 1M audio input/output tokens for the flagship tier, converted at "
                    + "OpenAI's documented ~1 token/100ms input, ~1 token/50ms output audio rate; range "
                    + "reflects uncached vs. prompt-cached sessions from real measured call data.";

    private static final String OPENAI_REALTIME_MINI_SOURCE =
            "OpenAI's own Realtime API pricing (developers.openai.com/api/docs/pricing, read Aug 2026): "
                    + "$10/$20 per 1M audio input/output tokens (mini tier is ~1/3 the flagship's price), "
                    + "same token-rate conversion as gpt-realtime.";

    private static final String RETELL_TEXT_LLM_SOURCE =
            "Retell AI's own published per-minute rate (retellai.com/pricing, read Aug 2026) for this "
                    + "model behind their cascading voice pipeline — used for reference only. Holos has no "
                    + "cascading STT->LLM->TTS pipeline yet (see ModelIntegrationStatus), so this model "
                    + "cannot back a Holos voice agent until that pipeline is built; the number shows what "
                    + "the market currently charges for it in that role.";

    private static final String TELEPHONY_INDIA_SOURCE =
            "docs/technology-stack.md's own sourced estimate: Indian domestic PSTN termination via CPaaS "
                    + "(Exotel/Kaleyra) runs roughly INR0.30-0.80/min, converted at ~83 INR/USD; raw SIP "
                    + "trunking at volume goes lower still.";

    private static final String TELEPHONY_GLOBAL_SOURCE =
            "docs/technology-stack.md's own sourced estimate: Twilio US PSTN termination at "
                    + "$0.013-$0.018/min depending on route.";

    public ModelCatalogResponse catalog() {
        return new ModelCatalogResponse(
                List.of(
                        new ModelCatalogEntry(
                                OPENAI, "gpt-realtime-1.5", "GPT Realtime 1.5",
                                SPEECH_TO_SPEECH, LIVE,
                                new CostPerMinuteEstimate(0.06, 0.11, OPENAI_REALTIME_SOURCE),
                                "Holos's actual default today (agent.realtime.openai-model), set once "
                                        + "platform-wide via REALTIME_PROVIDER=openai -- not yet selectable "
                                        + "per tenant or per agent despite AgentVersion.llmModel existing as "
                                        + "a field; nothing in the runtime reads that column yet."
                        ),
                        new ModelCatalogEntry(
                                OPENAI, "gpt-realtime-mini", "GPT Realtime Mini",
                                SPEECH_TO_SPEECH, PLANNED,
                                new CostPerMinuteEstimate(0.02, 0.05, OPENAI_REALTIME_MINI_SOURCE),
                                "Reachable today only by changing the platform-wide "
                                        + "OPENAI_REALTIME_MODEL env var (same single-model-for-everyone "
                                        + "limitation as gpt-realtime-1.5 above) -- not yet a per-tenant choice."
                        ),
                        new ModelCatalogEntry(
                                OPENAI, "gpt-5", "GPT-5",
                                TEXT_LLM, PLANNED,
                                new CostPerMinuteEstimate(0.04, 0.04, RETELL_TEXT_LLM_SOURCE),
                                "Cascading-pipeline model; see category note."
                        ),
                        new ModelCatalogEntry(
                                OPENAI, "gpt-5-mini", "GPT-5 Mini",
                                TEXT_LLM, PLANNED,
                                new CostPerMinuteEstimate(0.012, 0.012, RETELL_TEXT_LLM_SOURCE),
                                "Cascading-pipeline model; see category note."
                        ),
                        new ModelCatalogEntry(
                                ANTHROPIC, "claude-sonnet-5", "Claude Sonnet 5",
                                TEXT_LLM, PLANNED,
                                new CostPerMinuteEstimate(0.08, 0.08, RETELL_TEXT_LLM_SOURCE),
                                "Cascading-pipeline model; see category note."
                        ),
                        new ModelCatalogEntry(
                                ANTHROPIC, "claude-haiku-4.5", "Claude Haiku 4.5",
                                TEXT_LLM, PLANNED,
                                new CostPerMinuteEstimate(0.025, 0.025, RETELL_TEXT_LLM_SOURCE),
                                "Cascading-pipeline model; see category note."
                        ),
                        new ModelCatalogEntry(
                                GOOGLE, "gemini-3.6-flash", "Gemini 3.6 Flash",
                                TEXT_LLM, PLANNED,
                                new CostPerMinuteEstimate(0.069, 0.069, RETELL_TEXT_LLM_SOURCE),
                                "Cascading-pipeline model; see category note."
                        ),
                        new ModelCatalogEntry(
                                GOOGLE, "gemini-3.5-flash-lite", "Gemini 3.5 Flash Lite",
                                TEXT_LLM, PLANNED,
                                new CostPerMinuteEstimate(0.023, 0.023, RETELL_TEXT_LLM_SOURCE),
                                "Cascading-pipeline model; see category note."
                        )
                ),
                List.of(
                        new TelephonyCostEstimate(
                                MarketProfile.INDIA,
                                new CostPerMinuteEstimate(0.0036, 0.0096, TELEPHONY_INDIA_SOURCE)
                        ),
                        new TelephonyCostEstimate(
                                MarketProfile.GLOBAL,
                                new CostPerMinuteEstimate(0.013, 0.018, TELEPHONY_GLOBAL_SOURCE)
                        )
                ),
                "AI model cost and telephony cost are shown separately, not blended into one number -- "
                        + "they vary independently (carrier/route for telephony, cached-vs-uncached prompts "
                        + "for the model) and blending them would produce a more precise-looking but less "
                        + "honest figure. Every number here is a real, sourced estimate (see each entry's "
                        + "notes/source), not a quote -- actual per-call cost depends on call length, prompt "
                        + "caching, and tool-call volume."
        );
    }
}
