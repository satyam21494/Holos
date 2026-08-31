package com.holos.config;

import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "agent")
public class AgentProperties {

    @NotBlank
    private String publicBaseUrl = "http://localhost:8080";

    @NotBlank
    private String bankName = "Holos";

    private final Realtime realtime = new Realtime();
    private final Voice voice = new Voice();
    private final Security security = new Security();
    private final Orchestration orchestration = new Orchestration();
    private final Handoff handoff = new Handoff();
    private final Observability observability = new Observability();

    public String getPublicBaseUrl() {
        return publicBaseUrl;
    }

    public void setPublicBaseUrl(String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public Realtime getRealtime() {
        return realtime;
    }

    public Voice getVoice() {
        return voice;
    }

    public Security getSecurity() {
        return security;
    }

    public Orchestration getOrchestration() {
        return orchestration;
    }

    public Handoff getHandoff() {
        return handoff;
    }

    public Observability getObservability() {
        return observability;
    }

    public static class Observability {
        /**
         * Adds a tenant label to conversation metrics so one tenant's traffic can be read
         * independently. Every distinct tenant multiplies the series count for each labelled metric,
         * so an operator running many small tenants can turn this off and rely on the audit trail
         * for per-tenant analysis instead.
         */
        private boolean tenantMetricLabel = true;

        public boolean isTenantMetricLabel() {
            return tenantMetricLabel;
        }

        public void setTenantMetricLabel(boolean tenantMetricLabel) {
            this.tenantMetricLabel = tenantMetricLabel;
        }
    }

    /** Where escalated conversations are sent. */
    public static class Handoff {
        /** Provider id; "logging" (the default) records the handoff without placing a transfer. */
        private String provider = "logging";

        /** PSTN, SIP, CCAAS, or CALLBACK_QUEUE. */
        private String channel = "CALLBACK_QUEUE";

        /** Destination for the chosen channel: a number, SIP URI, or queue id. */
        private String destination = "";

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getChannel() {
            return channel;
        }

        public void setChannel(String channel) {
            this.channel = channel;
        }

        public String getDestination() {
            return destination;
        }

        public void setDestination(String destination) {
            this.destination = destination;
        }
    }

    public static class Orchestration {
        private final IntentInference intentInference = new IntentInference();
        private final TurnTaking turnTaking = new TurnTaking();

        public IntentInference getIntentInference() {
            return intentInference;
        }

        public TurnTaking getTurnTaking() {
            return turnTaking;
        }
    }

    /** Turn-taking and interruption limits. */
    public static class TurnTaking {
        /**
         * Sustained customer speech required before the agent is interrupted. Short enough to feel
         * responsive, long enough that a cough or a door does not cut the agent off mid-sentence.
         */
        private Duration bargeInThreshold = Duration.ofMillis(300);

        public Duration getBargeInThreshold() {
            return bargeInThreshold;
        }

        public void setBargeInThreshold(Duration bargeInThreshold) {
            this.bargeInThreshold = bargeInThreshold;
        }
    }

    /**
     * Budget and safety limits for the optional model-backed intent proposal. Defaults are chosen so
     * that leaving this untouched keeps the platform fully deterministic.
     */
    public static class IntentInference {
        /** Provider id; "disabled" (the default) means no model is ever consulted. */
        private String provider = "disabled";

        /** Hard per-turn budget. A voice turn cannot afford to wait on a slow provider. */
        private Duration timeout = Duration.ofMillis(400);

        /** Utterance characters sent to the provider; longer input is truncated. */
        private int maxUtteranceCharacters = 400;

        /**
         * Only consult the model when deterministic confidence is below this. Above it, keyword
         * matching already has a clear answer and a model call would add latency for nothing.
         */
        private double deterministicConfidenceFloor = 0.6;

        /**
         * Ceiling applied to any model-reported confidence. Keeps a confident-sounding proposal from
         * outranking deterministic matches or clearing the low-confidence escalation threshold.
         */
        private double maxProposalConfidence = 0.75;

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public Duration getTimeout() {
            return timeout;
        }

        public void setTimeout(Duration timeout) {
            this.timeout = timeout;
        }

        public int getMaxUtteranceCharacters() {
            return maxUtteranceCharacters;
        }

        public void setMaxUtteranceCharacters(int maxUtteranceCharacters) {
            this.maxUtteranceCharacters = maxUtteranceCharacters;
        }

        public double getDeterministicConfidenceFloor() {
            return deterministicConfidenceFloor;
        }

        public void setDeterministicConfidenceFloor(double deterministicConfidenceFloor) {
            this.deterministicConfidenceFloor = deterministicConfidenceFloor;
        }

        public double getMaxProposalConfidence() {
            return maxProposalConfidence;
        }

        public void setMaxProposalConfidence(double maxProposalConfidence) {
            this.maxProposalConfidence = maxProposalConfidence;
        }
    }

    public static class Realtime {
        @NotBlank
        private String provider = "mock";

        @NotBlank
        private String openaiModel = "gpt-realtime-1.5";

        private String openaiApiKey = "";
        private String openaiUrl = "wss://api.openai.com/v1/realtime";
        private String openaiVoice = "cedar";
        private String inputAudioFormat = "pcm16";
        private String outputAudioFormat = "pcm16";

        /** Where the Stage 1 media runtime (media-runtime/) is listening. See docs/holos-rebuild-plan.md §7. */
        private String mediaRuntimeHost = "localhost";
        private int mediaRuntimePort = 50061;

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getOpenaiModel() {
            return openaiModel;
        }

        public void setOpenaiModel(String openaiModel) {
            this.openaiModel = openaiModel;
        }

        public String getOpenaiApiKey() {
            return openaiApiKey;
        }

        public void setOpenaiApiKey(String openaiApiKey) {
            this.openaiApiKey = openaiApiKey;
        }

        public String getOpenaiUrl() {
            return openaiUrl;
        }

        public void setOpenaiUrl(String openaiUrl) {
            this.openaiUrl = openaiUrl;
        }

        public String getOpenaiVoice() {
            return openaiVoice;
        }

        public void setOpenaiVoice(String openaiVoice) {
            this.openaiVoice = openaiVoice;
        }

        public String getInputAudioFormat() {
            return inputAudioFormat;
        }

        public void setInputAudioFormat(String inputAudioFormat) {
            this.inputAudioFormat = inputAudioFormat;
        }

        public String getOutputAudioFormat() {
            return outputAudioFormat;
        }

        public void setOutputAudioFormat(String outputAudioFormat) {
            this.outputAudioFormat = outputAudioFormat;
        }

        public String getMediaRuntimeHost() {
            return mediaRuntimeHost;
        }

        public void setMediaRuntimeHost(String mediaRuntimeHost) {
            this.mediaRuntimeHost = mediaRuntimeHost;
        }

        public int getMediaRuntimePort() {
            return mediaRuntimePort;
        }

        public void setMediaRuntimePort(int mediaRuntimePort) {
            this.mediaRuntimePort = mediaRuntimePort;
        }
    }

    public static class Voice {
        private boolean browserDemoEnabled = true;
        private final Twilio twilio = new Twilio();
        private final Exotel exotel = new Exotel();
        private final Plivo plivo = new Plivo();
        private final Kaleyra kaleyra = new Kaleyra();
        private final HolosGateway holosGateway = new HolosGateway();
        private final OpenAi openai = new OpenAi();

        public boolean isBrowserDemoEnabled() {
            return browserDemoEnabled;
        }

        public void setBrowserDemoEnabled(boolean browserDemoEnabled) {
            this.browserDemoEnabled = browserDemoEnabled;
        }

        public Twilio getTwilio() {
            return twilio;
        }

        public Exotel getExotel() {
            return exotel;
        }

        public Plivo getPlivo() {
            return plivo;
        }

        public Kaleyra getKaleyra() {
            return kaleyra;
        }

        public HolosGateway getHolosGateway() {
            return holosGateway;
        }

        public OpenAi getOpenai() {
            return openai;
        }
    }

    public static class Twilio {
        private boolean validateSignature = false;
        private String accountSid = "";
        private String authToken = "";
        private String fromNumber = "";
        private String demoToNumber = "";
        private String inboundPath = "/voice/twilio/inbound";
        private String statusCallbackPath = "/voice/twilio/status";
        private String conferencePath = "/voice/twilio/conference";

        // WhatsApp (com.holos.provider.whatsapp.TwilioWhatsAppClient), same account credentials
        // as above -- Twilio routes WhatsApp through the same Messages resource voice calls use
        // for outbound SMS, just with a "whatsapp:" prefix on the addresses. A distinct field, not
        // a reuse of fromNumber: a WhatsApp sender must be specifically registered with Meta, and
        // in practice is rarely the same number used for voice calls.
        private String whatsappFromNumber = "";

        public boolean isValidateSignature() {
            return validateSignature;
        }

        public void setValidateSignature(boolean validateSignature) {
            this.validateSignature = validateSignature;
        }

        public String getAccountSid() {
            return accountSid;
        }

        public void setAccountSid(String accountSid) {
            this.accountSid = accountSid;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }

        public String getFromNumber() {
            return fromNumber;
        }

        public void setFromNumber(String fromNumber) {
            this.fromNumber = fromNumber;
        }

        public String getDemoToNumber() {
            return demoToNumber;
        }

        public void setDemoToNumber(String demoToNumber) {
            this.demoToNumber = demoToNumber;
        }

        public String getInboundPath() {
            return inboundPath;
        }

        public void setInboundPath(String inboundPath) {
            this.inboundPath = inboundPath;
        }

        public String getStatusCallbackPath() {
            return statusCallbackPath;
        }

        public void setStatusCallbackPath(String statusCallbackPath) {
            this.statusCallbackPath = statusCallbackPath;
        }

        public String getConferencePath() {
            return conferencePath;
        }

        public void setConferencePath(String conferencePath) {
            this.conferencePath = conferencePath;
        }

        public String getWhatsappFromNumber() {
            return whatsappFromNumber;
        }

        public void setWhatsappFromNumber(String whatsappFromNumber) {
            this.whatsappFromNumber = whatsappFromNumber;
        }
    }

    public static class Exotel {
        private boolean validateSignature = false;
        private String token = "";
        private String inboundPath = "/voice/exotel/inbound";
        private String statusCallbackPath = "/voice/exotel/status";

        // Outbound API credentials, used only by number provisioning today (see
        // com.holos.telephony) -- the inbound webhook fields above predate these and serve an
        // entirely different purpose (validating a call Exotel is sending us, not us calling out).
        private String apiKey = "";
        private String apiToken = "";
        private String accountSid = "";
        /** Mumbai region by default, matching this codebase's India-first telephony focus (see
         * docs/technology-stack.md). Singapore is api.exotel.com. */
        private String subdomain = "api.in.exotel.com";

        // SMS (com.holos.provider.sms.ExotelSmsClient), same account as the outbound API
        // credentials above -- Exotel's SMS API is part of the same account, not a separate
        // product with its own credentials.
        private String smsSenderId = "";
        /** DLT template linkage: India requires every commercial SMS sender id to be registered on
         * a carrier DLT (Distributed Ledger Technology) portal with its exact message template
         * pre-approved. Exotel's own API docs state the sender id "should be linked with the SMS
         * template as registered on DLT portal" -- both fields are sent to Exotel only when
         * non-blank, since a tenant without DLT registration cannot legally send commercial SMS in
         * India at all, not something this codebase can default around. */
        private String smsDltEntityId = "";
        private String smsDltTemplateId = "";

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getApiToken() {
            return apiToken;
        }

        public void setApiToken(String apiToken) {
            this.apiToken = apiToken;
        }

        public String getAccountSid() {
            return accountSid;
        }

        public void setAccountSid(String accountSid) {
            this.accountSid = accountSid;
        }

        public String getSubdomain() {
            return subdomain;
        }

        public void setSubdomain(String subdomain) {
            this.subdomain = subdomain;
        }

        public boolean isValidateSignature() {
            return validateSignature;
        }

        public void setValidateSignature(boolean validateSignature) {
            this.validateSignature = validateSignature;
        }

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }

        public String getInboundPath() {
            return inboundPath;
        }

        public void setInboundPath(String inboundPath) {
            this.inboundPath = inboundPath;
        }

        public String getStatusCallbackPath() {
            return statusCallbackPath;
        }

        public void setStatusCallbackPath(String statusCallbackPath) {
            this.statusCallbackPath = statusCallbackPath;
        }

        public String getSmsSenderId() {
            return smsSenderId;
        }

        public void setSmsSenderId(String smsSenderId) {
            this.smsSenderId = smsSenderId;
        }

        public String getSmsDltEntityId() {
            return smsDltEntityId;
        }

        public void setSmsDltEntityId(String smsDltEntityId) {
            this.smsDltEntityId = smsDltEntityId;
        }

        public String getSmsDltTemplateId() {
            return smsDltTemplateId;
        }

        public void setSmsDltTemplateId(String smsDltTemplateId) {
            this.smsDltTemplateId = smsDltTemplateId;
        }
    }

    /**
     * Holos's own in-house SMS gateway ({@code com.holos.provider.sms.HolosGatewaySmsClient}) --
     * the real replacement for Exotel as this codebase's default India SMS path, per an explicit
     * decision to move off a third-party vendor. Scaffolded structurally identical to {@link
     * Exotel} (same field shape: account id, api key/token pair, base host, SMS sender id and DLT
     * linkage) so the resolver/routing/metering code paths need no special-casing -- {@code
     * baseHost}/{@code accountId}/{@code apiKey}/{@code apiToken} below are placeholders until the
     * real gateway's actual endpoint and auth scheme are filled in; nothing here is fabricated
     * against a real spec that doesn't exist yet.
     */
    public static class HolosGateway {
        private String accountId = "";
        private String apiKey = "";
        private String apiToken = "";
        /** Placeholder -- replace with the real in-house gateway's actual host once known. Built
         * the same "https://" + host shape {@link Exotel}/{@link Kaleyra} already use. */
        private String baseHost = "sms-gateway.holos.internal";
        private String smsSenderId = "";
        private String smsDltEntityId = "";
        private String smsDltTemplateId = "";

        public String getAccountId() {
            return accountId;
        }

        public void setAccountId(String accountId) {
            this.accountId = accountId;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getApiToken() {
            return apiToken;
        }

        public void setApiToken(String apiToken) {
            this.apiToken = apiToken;
        }

        public String getBaseHost() {
            return baseHost;
        }

        public void setBaseHost(String baseHost) {
            this.baseHost = baseHost;
        }

        public String getSmsSenderId() {
            return smsSenderId;
        }

        public void setSmsSenderId(String smsSenderId) {
            this.smsSenderId = smsSenderId;
        }

        public String getSmsDltEntityId() {
            return smsDltEntityId;
        }

        public void setSmsDltEntityId(String smsDltEntityId) {
            this.smsDltEntityId = smsDltEntityId;
        }

        public String getSmsDltTemplateId() {
            return smsDltTemplateId;
        }

        public void setSmsDltTemplateId(String smsDltTemplateId) {
            this.smsDltTemplateId = smsDltTemplateId;
        }
    }

    /** Plivo account and feature gates. Cost-incurring operations remain disabled by default. */
    public static class Plivo {
        private String authId = "";
        private String authToken = "";
        private String baseUrl = "https://api.plivo.com";
        private String sipTrunkDomain = "";
        private String referTransport = "logging";
        private boolean numberManagementEnabled = false;
        private boolean sipManagementEnabled = false;
        private boolean allowPurchases = false;
        private boolean allowReleases = false;

        public String getAuthId() {
            return authId;
        }

        public void setAuthId(String authId) {
            this.authId = authId;
        }

        public String getAuthToken() {
            return authToken;
        }

        public void setAuthToken(String authToken) {
            this.authToken = authToken;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getSipTrunkDomain() {
            return sipTrunkDomain;
        }

        public void setSipTrunkDomain(String sipTrunkDomain) {
            this.sipTrunkDomain = sipTrunkDomain;
        }

        public String getReferTransport() {
            return referTransport;
        }

        public void setReferTransport(String referTransport) {
            this.referTransport = referTransport;
        }

        public boolean isNumberManagementEnabled() {
            return numberManagementEnabled;
        }

        public void setNumberManagementEnabled(boolean numberManagementEnabled) {
            this.numberManagementEnabled = numberManagementEnabled;
        }

        public boolean isSipManagementEnabled() {
            return sipManagementEnabled;
        }

        public void setSipManagementEnabled(boolean sipManagementEnabled) {
            this.sipManagementEnabled = sipManagementEnabled;
        }

        public boolean isAllowPurchases() {
            return allowPurchases;
        }

        public void setAllowPurchases(boolean allowPurchases) {
            this.allowPurchases = allowPurchases;
        }

        public boolean isAllowReleases() {
            return allowReleases;
        }

        public void setAllowReleases(boolean allowReleases) {
            this.allowReleases = allowReleases;
        }
    }

    /** Platform master Kaleyra account -- used two ways, mirroring {@link Exotel}'s dual role for
     * SMS: (1) {@code com.holos.provider.telephony.TenantTelephonyCredentialService
     * #connectPlatformManagedKaleyra} wires a tenant's own DLT-approved sender id/entity/template
     * into this shared account, same as the Exotel platform-managed path; (2) {@code
     * TenantTelephonyCredentialResolver#kaleyraFor} falls back to it when a tenant has not
     * connected their own Kaleyra account at all. */
    public static class Kaleyra {
        private String sid = "";
        private String apiKey = "";
        /** India pod by default (confirmed: {@code api.in.kaleyra.io}), matching this codebase's
         * India-first telephony focus -- Kaleyra also has {@code api.ap.kaleyra.io} (Singapore) and
         * {@code api.eu.kaleyra.io} (EU) pods. */
        private String domain = "api.in.kaleyra.io";
        private String smsSenderId = "";
        private String smsDltEntityId = "";
        private String smsDltTemplateId = "";

        public String getSid() {
            return sid;
        }

        public void setSid(String sid) {
            this.sid = sid;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getDomain() {
            return domain;
        }

        public void setDomain(String domain) {
            this.domain = domain;
        }

        public String getSmsSenderId() {
            return smsSenderId;
        }

        public void setSmsSenderId(String smsSenderId) {
            this.smsSenderId = smsSenderId;
        }

        public String getSmsDltEntityId() {
            return smsDltEntityId;
        }

        public void setSmsDltEntityId(String smsDltEntityId) {
            this.smsDltEntityId = smsDltEntityId;
        }

        public String getSmsDltTemplateId() {
            return smsDltTemplateId;
        }

        public void setSmsDltTemplateId(String smsDltTemplateId) {
            this.smsDltTemplateId = smsDltTemplateId;
        }
    }

    public static class OpenAi {
        private boolean validateWebhook = false;
        private String webhookSecret = "";
        private String incomingPath = "/openai/realtime/incoming";

        public boolean isValidateWebhook() {
            return validateWebhook;
        }

        public void setValidateWebhook(boolean validateWebhook) {
            this.validateWebhook = validateWebhook;
        }

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }

        public String getIncomingPath() {
            return incomingPath;
        }

        public void setIncomingPath(String incomingPath) {
            this.incomingPath = incomingPath;
        }
    }

    public static class Security {
        private boolean enabled = true;
        private boolean requireVerifiedCustomerForAccountData = true;
        private boolean recordPiiInLogs = false;
        private String serviceApiKeyHeader = "X-Service-Api-Key";
        private String serviceApiKey = "";
        private List<String> corsAllowedOrigins = List.of("http://localhost:8080");
        /** JWT claim holding the tenant ids a principal may operate on. */
        private String jwtTenantClaim = "tenants";
        /** JWT claim holding {@code TENANT_ADMIN}/{@code AGENT_DESIGNER} role names, mapped to
         * {@code ROLE_*} authorities by {@code JwtRoleAuthoritiesConverter}. No such mapping
         * existed before this property -- a bearer JWT previously granted no Holos role authority
         * at all, regardless of its claims, and so could never reach a {@code /api/v1/tenants/**}
         * route no matter what it asserted. */
        private String jwtRolesClaim = "roles";
        /** Tenant-bound integration credentials, keyed by tenant id. Supply via secret references only. */
        private Map<String, String> tenantApiKeys = new LinkedHashMap<>();
        private final Oauth2 oauth2 = new Oauth2();
        private final Sso sso = new Sso();
        private final Users users = new Users();

        public String getJwtTenantClaim() {
            return jwtTenantClaim;
        }

        public void setJwtTenantClaim(String jwtTenantClaim) {
            this.jwtTenantClaim = jwtTenantClaim;
        }

        public String getJwtRolesClaim() {
            return jwtRolesClaim;
        }

        public void setJwtRolesClaim(String jwtRolesClaim) {
            this.jwtRolesClaim = jwtRolesClaim;
        }

        public Map<String, String> getTenantApiKeys() {
            return tenantApiKeys;
        }

        public void setTenantApiKeys(Map<String, String> tenantApiKeys) {
            this.tenantApiKeys = tenantApiKeys == null ? new LinkedHashMap<>() : tenantApiKeys;
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isRequireVerifiedCustomerForAccountData() {
            return requireVerifiedCustomerForAccountData;
        }

        public void setRequireVerifiedCustomerForAccountData(boolean requireVerifiedCustomerForAccountData) {
            this.requireVerifiedCustomerForAccountData = requireVerifiedCustomerForAccountData;
        }

        public boolean isRecordPiiInLogs() {
            return recordPiiInLogs;
        }

        public void setRecordPiiInLogs(boolean recordPiiInLogs) {
            this.recordPiiInLogs = recordPiiInLogs;
        }

        public String getServiceApiKeyHeader() {
            return serviceApiKeyHeader;
        }

        public void setServiceApiKeyHeader(String serviceApiKeyHeader) {
            this.serviceApiKeyHeader = serviceApiKeyHeader;
        }

        public String getServiceApiKey() {
            return serviceApiKey;
        }

        public void setServiceApiKey(String serviceApiKey) {
            this.serviceApiKey = serviceApiKey;
        }

        public List<String> getCorsAllowedOrigins() {
            return corsAllowedOrigins;
        }

        public void setCorsAllowedOrigins(List<String> corsAllowedOrigins) {
            this.corsAllowedOrigins = corsAllowedOrigins;
        }

        public Oauth2 getOauth2() {
            return oauth2;
        }

        public Sso getSso() {
            return sso;
        }

        public Users getUsers() {
            return users;
        }
    }

    /**
     * Browser-based SSO login (SAML2/OIDC), distinct from {@link Oauth2} above -- that block
     * configures this app as an OAuth2 *resource server* validating bearer tokens issued
     * elsewhere; this flag gates the app also acting as a SAML2/OIDC *relying party*, redirecting a
     * browser to a tenant's own IdP and back. Off by default like every other real provider
     * integration in this codebase; per-tenant IdP connections live in {@code com.holos.security.sso}.
     */
    public static class Sso {
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    public static class Oauth2 {
        private String issuerUri = "";
        private String jwkSetUri = "";
        private String audience = "bank-voice-agent";

        public String getIssuerUri() {
            return issuerUri;
        }

        public void setIssuerUri(String issuerUri) {
            this.issuerUri = issuerUri;
        }

        public String getJwkSetUri() {
            return jwkSetUri;
        }

        public void setJwkSetUri(String jwkSetUri) {
            this.jwkSetUri = jwkSetUri;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }
    }

    public static class Users {
        private final User admin = new User("admin", "{noop}admin");
        private final User support = new User("support", "{noop}support");
        private final User operator = new User("operator", "{noop}operator");
        private final User auditor = new User("auditor", "{noop}auditor");

        public User getAdmin() {
            return admin;
        }

        public User getSupport() {
            return support;
        }

        public User getOperator() {
            return operator;
        }

        public User getAuditor() {
            return auditor;
        }
    }

    public static class User {
        private String username;
        private String password;

        public User(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
