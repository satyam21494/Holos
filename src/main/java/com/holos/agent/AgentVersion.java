package com.holos.agent;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One authored, versioned revision of an {@link AgentDefinition}. Immutable in the fields that
 * matter (type, prompt, graph, tool bindings) once created — a version is never edited in place,
 * a new one is created and promoted; see {@link AgentVersionStatus}.
 *
 * <p>{@code graphJson}/{@code toolBindingsJson}/{@code knowledgeBaseRefsJson} are plain JSON text,
 * not native {@code jsonb} — see the migration for why. {@link AgentVersionService} owns
 * (de)serialization and, for {@link AgentType#CONVERSATION_FLOW}, runs every graph through
 * {@link FlowGraphValidator} before a row is ever written.
 */
@Entity
@Table(name = "agent_version")
public class AgentVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "version_id", nullable = false, unique = true, updatable = false, length = 80)
    private String versionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "agent_definition_id", nullable = false, updatable = false)
    private AgentDefinition agentDefinition;

    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AgentVersionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "agent_type", nullable = false, updatable = false, length = 30)
    private AgentType agentType;

    // None of the seven fields below carry updatable=false. That is deliberate, not an oversight:
    // see AgentVersionService.updateDraft's javadoc for why a DRAFT version is mutable in place
    // (autosave needs a real target to save into) while STAGING/PRODUCTION/ARCHIVED stay exactly as
    // immutable as this class's own header javadoc has always promised -- the invariant is enforced
    // by that one service method checking status before ever calling a setter here, not by the JPA
    // column mapping, the same split promoteTo's forward-only rule already uses.

    @Column(name = "prompt_text", length = 8000)
    private String promptText;

    @Column(name = "graph_json", length = 20000)
    private String graphJson;

    @Column(name = "tool_bindings_json", nullable = false, length = 4000)
    private String toolBindingsJson;

    @Column(name = "knowledge_base_refs_json", nullable = false, length = 4000)
    private String knowledgeBaseRefsJson;

    /** See {@link AgentVoiceConfig} — null means "use the platform default for this tenant's market." */
    @Column(name = "voice_id", length = 120)
    private String voiceId;

    @Column(name = "language_code", length = 20)
    private String languageCode;

    @Column(name = "llm_model", length = 80)
    private String llmModel;

    /** See {@link AgentBehaviorConfig} — every field null means every one falls back to the
     * platform default. */
    @Column(name = "welcome_message", length = 2000)
    private String welcomeMessage;

    @Enumerated(EnumType.STRING)
    @Column(name = "who_speaks_first", length = 20)
    private WhoSpeaksFirst whoSpeaksFirst;

    @Column(name = "pause_before_speaking_ms")
    private Integer pauseBeforeSpeakingMs;

    @Column(name = "interruption_sensitivity")
    private Integer interruptionSensitivity;

    @Column(name = "reminder_interval_seconds")
    private Integer reminderIntervalSeconds;

    @Column(name = "reminder_count")
    private Integer reminderCount;

    @Column(name = "voicemail_detection_enabled")
    private Boolean voicemailDetectionEnabled;

    @Column(name = "ivr_hangup_enabled")
    private Boolean ivrHangupEnabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_retention_policy", length = 20)
    private DataRetentionPolicy dataRetentionPolicy;

    @Enumerated(EnumType.STRING)
    @Column(name = "pii_handling", length = 30)
    private PiiHandling piiHandling;

    /** {@code {{key}}} defaults a builder can reference in {@code promptText} — see
     * {@code BankingVoiceAgentService.resolveSystemInstructions} for where interpolation actually
     * happens today (SINGLE_PROMPT only; CONVERSATION_FLOW's spoken text is generated per-node by
     * hand-coded workflow classes, a different, larger surface not covered by this field yet).
     * Plain JSON text, matching graphJson's own documented reason. */
    @Column(name = "default_dynamic_variables_json", length = 4000)
    private String defaultDynamicVariablesJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "promoted_at")
    private Instant promotedAt;

    @Column(name = "promoted_by", length = 120)
    private String promotedBy;

    /** This version's share of A/B traffic when more than one {@code PRODUCTION} version of the
     * same {@link AgentDefinition} exists — see {@link AgentVersionTrafficRouter}. Null means
     * "unset": when exactly one {@code PRODUCTION} version exists it is irrelevant (that version
     * gets every call regardless), and when two or more do, the unset ones split whatever
     * percentage the explicitly-set ones didn't claim, evenly. Mutable (unlike every other field on
     * this otherwise-immutable-once-created entity) because it is traffic-routing configuration,
     * not authored content — changing a split does not change what either version says or does. */
    @Column(name = "traffic_percentage")
    private Integer trafficPercentage;

    /** Optimistic-lock counter: Hibernate bumps it on every write to this row (draft autosave,
     * promotion, traffic split). A client that loaded revision N and saves against a row that has
     * since moved on is told it is stale instead of silently overwriting someone else's edit. */
    @jakarta.persistence.Version
    @Column(name = "revision", nullable = false)
    private Long revision;

    protected AgentVersion() {
    }

    AgentVersion(
            AgentDefinition agentDefinition,
            int versionNumber,
            AgentType agentType,
            String promptText,
            String graphJson,
            String toolBindingsJson,
            String knowledgeBaseRefsJson
    ) {
        this(agentDefinition, versionNumber, agentType, promptText, graphJson, toolBindingsJson,
                knowledgeBaseRefsJson, AgentVoiceConfig.UNSET);
    }

    AgentVersion(
            AgentDefinition agentDefinition,
            int versionNumber,
            AgentType agentType,
            String promptText,
            String graphJson,
            String toolBindingsJson,
            String knowledgeBaseRefsJson,
            AgentVoiceConfig voiceConfig
    ) {
        this(agentDefinition, versionNumber, agentType, promptText, graphJson, toolBindingsJson,
                knowledgeBaseRefsJson, voiceConfig, AgentBehaviorConfig.UNSET, null);
    }

    AgentVersion(
            AgentDefinition agentDefinition,
            int versionNumber,
            AgentType agentType,
            String promptText,
            String graphJson,
            String toolBindingsJson,
            String knowledgeBaseRefsJson,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            String defaultDynamicVariablesJson
    ) {
        this.versionId = "ver_" + UUID.randomUUID();
        this.agentDefinition = Objects.requireNonNull(agentDefinition, "agentDefinition");
        this.versionNumber = versionNumber;
        this.status = AgentVersionStatus.DRAFT;
        this.agentType = Objects.requireNonNull(agentType, "agentType");
        this.promptText = promptText;
        this.graphJson = graphJson;
        this.toolBindingsJson = Objects.requireNonNull(toolBindingsJson, "toolBindingsJson");
        this.knowledgeBaseRefsJson = Objects.requireNonNull(knowledgeBaseRefsJson, "knowledgeBaseRefsJson");
        applyVoiceConfig(voiceConfig);
        applyBehaviorConfig(behaviorConfig);
        this.defaultDynamicVariablesJson = defaultDynamicVariablesJson;
    }

    private void applyVoiceConfig(AgentVoiceConfig voiceConfig) {
        AgentVoiceConfig config = voiceConfig == null ? AgentVoiceConfig.UNSET : voiceConfig;
        this.voiceId = config.voiceId();
        this.languageCode = config.languageCode();
        this.llmModel = config.llmModel();
    }

    private void applyBehaviorConfig(AgentBehaviorConfig behaviorConfig) {
        AgentBehaviorConfig config = behaviorConfig == null ? AgentBehaviorConfig.UNSET : behaviorConfig;
        this.welcomeMessage = config.welcomeMessage();
        this.whoSpeaksFirst = config.whoSpeaksFirst();
        this.pauseBeforeSpeakingMs = config.pauseBeforeSpeakingMs();
        this.interruptionSensitivity = config.interruptionSensitivity();
        this.reminderIntervalSeconds = config.reminderIntervalSeconds();
        this.reminderCount = config.reminderCount();
        this.voicemailDetectionEnabled = config.voicemailDetectionEnabled();
        this.ivrHangupEnabled = config.ivrHangupEnabled();
        this.dataRetentionPolicy = config.dataRetentionPolicy();
        this.piiHandling = config.piiHandling();
    }

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    /**
     * Overwrites this DRAFT's own content in place — the mutation {@code
     * AgentVersionService.updateDraft} enforces {@code status == DRAFT} before ever calling. Package-
     * private for the same reason: this class does not re-check the invariant itself, the same
     * "the service enforces it, the entity trusts the call" split {@link #setTrafficPercentage}
     * already documents for its own caller-validated field. {@code agentType} is never among the
     * parameters — whether a draft is SINGLE_PROMPT or CONVERSATION_FLOW is fixed at creation, the
     * one piece of identity autosave does not get to change.
     */
    void applyDraftUpdate(
            String promptText,
            String graphJson,
            AgentVoiceConfig voiceConfig,
            AgentBehaviorConfig behaviorConfig,
            String defaultDynamicVariablesJson,
            String toolBindingsJson
    ) {
        this.promptText = promptText;
        this.graphJson = graphJson;
        applyVoiceConfig(voiceConfig);
        applyBehaviorConfig(behaviorConfig);
        this.defaultDynamicVariablesJson = defaultDynamicVariablesJson;
        this.toolBindingsJson = Objects.requireNonNull(toolBindingsJson, "toolBindingsJson");
    }

    /**
     * Puts an {@code ARCHIVED} version back into service as part of a rollback. Package-private and
     * used only by {@link AgentVersionService#rollback}, which checks that the release history shows
     * this version really served as PRODUCTION; {@link #promoteTo} stays forward-only for everything
     * else. Any earlier traffic share is cleared so the restored version does not inherit a split
     * that was configured for a different set of live versions.
     */
    void restoreToProduction(String restoredBy) {
        if (this.status != AgentVersionStatus.ARCHIVED) {
            throw new AgentVersionPromotionException(
                    "Only an archived version can be restored; " + versionId + " is " + status + ".");
        }
        this.status = AgentVersionStatus.PRODUCTION;
        this.promotedAt = Instant.now();
        this.promotedBy = restoredBy;
        this.trafficPercentage = null;
    }

    /**
     * SHA-256 over everything a reviewer is actually approving: type, prompt, graph, tools, dynamic
     * variables and the voice/behaviour settings. Two versions with equal fingerprints say and do the
     * same thing, so an approval can be checked against current content instead of trusted blindly.
     */
    public String contentFingerprint() {
        String[] parts = {
                String.valueOf(agentType), promptText, graphJson, toolBindingsJson, defaultDynamicVariablesJson,
                voiceId, languageCode, llmModel, welcomeMessage, String.valueOf(whoSpeaksFirst),
                String.valueOf(pauseBeforeSpeakingMs), String.valueOf(interruptionSensitivity),
                String.valueOf(reminderIntervalSeconds), String.valueOf(reminderCount),
                String.valueOf(voicemailDetectionEnabled), String.valueOf(ivrHangupEnabled),
                String.valueOf(dataRetentionPolicy), String.valueOf(piiHandling)
        };
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            for (String part : parts) {
                digest.update(String.valueOf(part).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                digest.update((byte) 0x1f);
            }
            return java.util.HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    /** How many times this row has been written; see the field's own note. */
    public long getRevision() {
        return revision == null ? 0L : revision;
    }

    public void promoteTo(AgentVersionStatus target, String promotedBy) {
        if (this.status == AgentVersionStatus.ARCHIVED) {
            throw new AgentVersionPromotionException("Version " + versionId + " is archived and cannot be promoted.");
        }
        if (target.ordinal() <= this.status.ordinal() && target != AgentVersionStatus.ARCHIVED) {
            throw new AgentVersionPromotionException(
                    "Cannot promote version " + versionId + " from " + status + " to " + target
                            + " — promotion only moves forward.");
        }
        this.status = target;
        this.promotedAt = Instant.now();
        this.promotedBy = promotedBy;
    }

    public Long getId() {
        return id;
    }

    public String getVersionId() {
        return versionId;
    }

    public AgentDefinition getAgentDefinition() {
        return agentDefinition;
    }

    public int getVersionNumber() {
        return versionNumber;
    }

    public AgentVersionStatus getStatus() {
        return status;
    }

    public AgentType getAgentType() {
        return agentType;
    }

    public String getPromptText() {
        return promptText;
    }

    public String getGraphJson() {
        return graphJson;
    }

    public String getToolBindingsJson() {
        return toolBindingsJson;
    }

    public String getKnowledgeBaseRefsJson() {
        return knowledgeBaseRefsJson;
    }

    public String getVoiceId() {
        return voiceId;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public String getLlmModel() {
        return llmModel;
    }

    /** Convenience accessor for {@code AgentVersionService} and the response DTO — never null. */
    public AgentVoiceConfig getVoiceConfig() {
        return new AgentVoiceConfig(voiceId, languageCode, llmModel);
    }

    public String getWelcomeMessage() {
        return welcomeMessage;
    }

    public WhoSpeaksFirst getWhoSpeaksFirst() {
        return whoSpeaksFirst;
    }

    public Integer getPauseBeforeSpeakingMs() {
        return pauseBeforeSpeakingMs;
    }

    public Integer getInterruptionSensitivity() {
        return interruptionSensitivity;
    }

    public Integer getReminderIntervalSeconds() {
        return reminderIntervalSeconds;
    }

    public Integer getReminderCount() {
        return reminderCount;
    }

    public Boolean getVoicemailDetectionEnabled() {
        return voicemailDetectionEnabled;
    }

    public Boolean getIvrHangupEnabled() {
        return ivrHangupEnabled;
    }

    public DataRetentionPolicy getDataRetentionPolicy() {
        return dataRetentionPolicy;
    }

    public PiiHandling getPiiHandling() {
        return piiHandling;
    }

    /** Convenience accessor for {@code AgentVersionService} and the response DTO — never null. */
    public AgentBehaviorConfig getBehaviorConfig() {
        return new AgentBehaviorConfig(
                welcomeMessage, whoSpeaksFirst, pauseBeforeSpeakingMs, interruptionSensitivity,
                reminderIntervalSeconds, reminderCount, voicemailDetectionEnabled, ivrHangupEnabled,
                dataRetentionPolicy, piiHandling
        );
    }

    public String getDefaultDynamicVariablesJson() {
        return defaultDynamicVariablesJson;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPromotedAt() {
        return promotedAt;
    }

    public String getPromotedBy() {
        return promotedBy;
    }

    public Integer getTrafficPercentage() {
        return trafficPercentage;
    }

    /** Validated by the caller ({@link AgentVersionService#setTrafficPercentage}), not here — this
     * setter trusts its input, the same "validate at the boundary" split
     * {@code KnowledgeBase.enableScheduledSync} already follows for its own cron string. */
    public void setTrafficPercentage(Integer trafficPercentage) {
        this.trafficPercentage = trafficPercentage;
    }
}
