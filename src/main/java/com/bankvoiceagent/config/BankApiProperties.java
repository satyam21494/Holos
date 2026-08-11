package com.bankvoiceagent.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Duration;
import java.net.URI;
import java.net.URISyntaxException;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "agent.bank-api")
public class BankApiProperties {

    @NotBlank
    @Pattern(regexp = "mock|http", message = "must be mock or http")
    private String provider = "mock";

    @NotBlank
    @Pattern(regexp = "generic|icici", message = "must be generic or icici")
    private String vendor = "generic";

    private String baseUrl = "";

    @NotBlank
    private String channel = "AI_VOICE";

    @Valid
    private final Http http = new Http();

    @Valid
    private final Auth auth = new Auth();

    @Valid
    private final Tls tls = new Tls();

    @Valid
    private final Endpoints endpoints = new Endpoints();

    @Valid
    private final ResponseMapping responseMapping = new ResponseMapping();

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String vendor) {
        this.vendor = vendor;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getChannel() {
        return channel;
    }

    public void setChannel(String channel) {
        this.channel = channel;
    }

    public Http getHttp() {
        return http;
    }

    public Auth getAuth() {
        return auth;
    }

    public Tls getTls() {
        return tls;
    }

    public Endpoints getEndpoints() {
        return endpoints;
    }

    public ResponseMapping getResponseMapping() {
        return responseMapping;
    }

    public void validateHttpProvider() {
        if (!"http".equalsIgnoreCase(provider)) {
            return;
        }
        require(baseUrl, "BANK_API_BASE_URL");
        if ("bearer".equalsIgnoreCase(auth.type)) {
            require(auth.bearerToken, "BANK_API_BEARER_TOKEN");
        }
        if ("oauth2".equalsIgnoreCase(auth.type)) {
            require(auth.oauth2.tokenUrl, "BANK_API_OAUTH2_TOKEN_URL");
            require(auth.oauth2.clientId, "BANK_API_OAUTH2_CLIENT_ID");
            require(auth.oauth2.clientSecret, "BANK_API_OAUTH2_CLIENT_SECRET");
        }
        if ("icici".equalsIgnoreCase(vendor)) {
            requireHttps(baseUrl);
            require(auth.apiKey, "BANK_API_API_KEY");
            if (!"apikey".equalsIgnoreCase(auth.apiKeyHeader)) {
                throw new IllegalStateException(
                        "BANK_API_API_KEY_HEADER must be apikey for ICICI Bank API requests."
                );
            }
        }
        if (tls.mtlsEnabled) {
            require(tls.keyStorePath, "BANK_API_KEY_STORE_PATH");
            require(tls.keyStorePassword, "BANK_API_KEY_STORE_PASSWORD");
        }
    }

    private static void require(String value, String environmentVariable) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(environmentVariable + " is required when BANK_API_PROVIDER=http.");
        }
    }

    private static void requireHttps(String value) {
        try {
            URI uri = new URI(value);
            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalStateException(
                        "BANK_API_BASE_URL must use HTTPS for ICICI Bank API requests."
                );
            }
        } catch (URISyntaxException exception) {
            throw new IllegalStateException(
                    "BANK_API_BASE_URL must be a valid HTTPS URL for ICICI Bank API requests.",
                    exception
            );
        }
    }

    public static class Http {
        @NotNull
        private Duration connectTimeout = Duration.ofSeconds(2);

        @NotNull
        private Duration readTimeout = Duration.ofSeconds(5);

        @Min(1)
        @Max(5)
        private int maxAttempts = 3;

        @NotNull
        private Duration retryBackoff = Duration.ofMillis(200);

        public Duration getConnectTimeout() {
            return connectTimeout;
        }

        public void setConnectTimeout(Duration connectTimeout) {
            this.connectTimeout = connectTimeout;
        }

        public Duration getReadTimeout() {
            return readTimeout;
        }

        public void setReadTimeout(Duration readTimeout) {
            this.readTimeout = readTimeout;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public Duration getRetryBackoff() {
            return retryBackoff;
        }

        public void setRetryBackoff(Duration retryBackoff) {
            this.retryBackoff = retryBackoff;
        }
    }

    public static class Auth {
        @NotBlank
        @Pattern(regexp = "none|bearer|oauth2", message = "must be none, bearer, or oauth2")
        private String type = "none";

        private String bearerToken = "";
        private String apiKey = "";

        @NotBlank
        private String apiKeyHeader = "X-API-Key";

        @Valid
        private final OAuth2 oauth2 = new OAuth2();

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getBearerToken() {
            return bearerToken;
        }

        public void setBearerToken(String bearerToken) {
            this.bearerToken = bearerToken;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getApiKeyHeader() {
            return apiKeyHeader;
        }

        public void setApiKeyHeader(String apiKeyHeader) {
            this.apiKeyHeader = apiKeyHeader;
        }

        public OAuth2 getOauth2() {
            return oauth2;
        }
    }

    public static class OAuth2 {
        private String tokenUrl = "";
        private String clientId = "";
        private String clientSecret = "";
        private String scope = "";
        private String audience = "";

        @NotBlank
        @Pattern(regexp = "basic|body", message = "must be basic or body")
        private String clientAuthenticationMethod = "basic";

        public String getTokenUrl() {
            return tokenUrl;
        }

        public void setTokenUrl(String tokenUrl) {
            this.tokenUrl = tokenUrl;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getClientSecret() {
            return clientSecret;
        }

        public void setClientSecret(String clientSecret) {
            this.clientSecret = clientSecret;
        }

        public String getScope() {
            return scope;
        }

        public void setScope(String scope) {
            this.scope = scope;
        }

        public String getAudience() {
            return audience;
        }

        public void setAudience(String audience) {
            this.audience = audience;
        }

        public String getClientAuthenticationMethod() {
            return clientAuthenticationMethod;
        }

        public void setClientAuthenticationMethod(String clientAuthenticationMethod) {
            this.clientAuthenticationMethod = clientAuthenticationMethod;
        }
    }

    public static class Tls {
        private boolean mtlsEnabled = false;
        private String keyStorePath = "";
        private String keyStorePassword = "";
        private String keyStoreType = "PKCS12";
        private String trustStorePath = "";
        private String trustStorePassword = "";
        private String trustStoreType = "JKS";

        public boolean isMtlsEnabled() {
            return mtlsEnabled;
        }

        public void setMtlsEnabled(boolean mtlsEnabled) {
            this.mtlsEnabled = mtlsEnabled;
        }

        public String getKeyStorePath() {
            return keyStorePath;
        }

        public void setKeyStorePath(String keyStorePath) {
            this.keyStorePath = keyStorePath;
        }

        public String getKeyStorePassword() {
            return keyStorePassword;
        }

        public void setKeyStorePassword(String keyStorePassword) {
            this.keyStorePassword = keyStorePassword;
        }

        public String getKeyStoreType() {
            return keyStoreType;
        }

        public void setKeyStoreType(String keyStoreType) {
            this.keyStoreType = keyStoreType;
        }

        public String getTrustStorePath() {
            return trustStorePath;
        }

        public void setTrustStorePath(String trustStorePath) {
            this.trustStorePath = trustStorePath;
        }

        public String getTrustStorePassword() {
            return trustStorePassword;
        }

        public void setTrustStorePassword(String trustStorePassword) {
            this.trustStorePassword = trustStorePassword;
        }

        public String getTrustStoreType() {
            return trustStoreType;
        }

        public void setTrustStoreType(String trustStoreType) {
            this.trustStoreType = trustStoreType;
        }
    }

    public static class Endpoints {
        @NotBlank
        private String customerLookupPath = "/customers/lookup";

        @NotBlank
        private String customerLookupCallerParameter = "caller";

        @NotBlank
        private String otpChallengePath = "/customers/{customerId}/otp/challenges";

        @NotBlank
        private String otpVerificationPath = "/otp/challenges/{challengeId}/verify";

        @NotBlank
        private String riskAssessmentPath = "/customers/{customerId}/risk-assessments";

        @NotBlank
        private String voiceBiometricPath = "/customers/{customerId}/voice-biometric/verifications";

        @NotBlank
        private String balancePath = "/customers/{customerId}/accounts/balance";

        @NotBlank
        private String balanceAccountTypeParameter = "accountType";

        @NotBlank
        private String cardBlockPath = "/customers/{customerId}/cards/primary/block";

        @NotBlank
        private String loanEmiPath = "/customers/{customerId}/loans/emi";

        @NotBlank
        private String loanTypeParameter = "loanType";

        public String getCustomerLookupPath() {
            return customerLookupPath;
        }

        public void setCustomerLookupPath(String customerLookupPath) {
            this.customerLookupPath = customerLookupPath;
        }

        public String getCustomerLookupCallerParameter() {
            return customerLookupCallerParameter;
        }

        public void setCustomerLookupCallerParameter(String customerLookupCallerParameter) {
            this.customerLookupCallerParameter = customerLookupCallerParameter;
        }

        public String getOtpChallengePath() {
            return otpChallengePath;
        }

        public void setOtpChallengePath(String otpChallengePath) {
            this.otpChallengePath = otpChallengePath;
        }

        public String getOtpVerificationPath() {
            return otpVerificationPath;
        }

        public void setOtpVerificationPath(String otpVerificationPath) {
            this.otpVerificationPath = otpVerificationPath;
        }

        public String getRiskAssessmentPath() {
            return riskAssessmentPath;
        }

        public void setRiskAssessmentPath(String riskAssessmentPath) {
            this.riskAssessmentPath = riskAssessmentPath;
        }

        public String getVoiceBiometricPath() {
            return voiceBiometricPath;
        }

        public void setVoiceBiometricPath(String voiceBiometricPath) {
            this.voiceBiometricPath = voiceBiometricPath;
        }

        public String getBalancePath() {
            return balancePath;
        }

        public void setBalancePath(String balancePath) {
            this.balancePath = balancePath;
        }

        public String getBalanceAccountTypeParameter() {
            return balanceAccountTypeParameter;
        }

        public void setBalanceAccountTypeParameter(String balanceAccountTypeParameter) {
            this.balanceAccountTypeParameter = balanceAccountTypeParameter;
        }

        public String getCardBlockPath() {
            return cardBlockPath;
        }

        public void setCardBlockPath(String cardBlockPath) {
            this.cardBlockPath = cardBlockPath;
        }

        public String getLoanEmiPath() {
            return loanEmiPath;
        }

        public void setLoanEmiPath(String loanEmiPath) {
            this.loanEmiPath = loanEmiPath;
        }

        public String getLoanTypeParameter() {
            return loanTypeParameter;
        }

        public void setLoanTypeParameter(String loanTypeParameter) {
            this.loanTypeParameter = loanTypeParameter;
        }
    }

    public static class ResponseMapping {
        @Valid
        private final Authentication authentication = new Authentication();

        @Valid
        private final Card card = new Card();

        @Valid
        private final Balance balance = new Balance();

        @Valid
        private final Loan loan = new Loan();

        public Authentication getAuthentication() {
            return authentication;
        }

        public Card getCard() {
            return card;
        }

        public Balance getBalance() {
            return balance;
        }

        public Loan getLoan() {
            return loan;
        }
    }

    public static class Authentication {
        @NotBlank
        private String customerId = "/customerId";

        @NotBlank
        private String kycStatus = "/kycStatus";

        @NotBlank
        private String maskedOtpDestination = "/maskedOtpDestination";

        @NotBlank
        private String active = "/active";

        @NotBlank
        private String otpChallengeId = "/challengeId";

        @NotBlank
        private String otpMaskedDestination = "/maskedDestination";

        @NotBlank
        private String otpExpiresAt = "/expiresAt";

        @NotBlank
        private String otpVerified = "/verified";

        @NotBlank
        private String riskLevel = "/riskLevel";

        @NotBlank
        private String riskReasonCode = "/reasonCode";

        @NotBlank
        private String biometricMatched = "/matched";

        @NotBlank
        private String biometricResultCode = "/resultCode";

        public String getCustomerId() {
            return customerId;
        }

        public void setCustomerId(String customerId) {
            this.customerId = customerId;
        }

        public String getKycStatus() {
            return kycStatus;
        }

        public void setKycStatus(String kycStatus) {
            this.kycStatus = kycStatus;
        }

        public String getMaskedOtpDestination() {
            return maskedOtpDestination;
        }

        public void setMaskedOtpDestination(String maskedOtpDestination) {
            this.maskedOtpDestination = maskedOtpDestination;
        }

        public String getActive() {
            return active;
        }

        public void setActive(String active) {
            this.active = active;
        }

        public String getOtpChallengeId() {
            return otpChallengeId;
        }

        public void setOtpChallengeId(String otpChallengeId) {
            this.otpChallengeId = otpChallengeId;
        }

        public String getOtpMaskedDestination() {
            return otpMaskedDestination;
        }

        public void setOtpMaskedDestination(String otpMaskedDestination) {
            this.otpMaskedDestination = otpMaskedDestination;
        }

        public String getOtpExpiresAt() {
            return otpExpiresAt;
        }

        public void setOtpExpiresAt(String otpExpiresAt) {
            this.otpExpiresAt = otpExpiresAt;
        }

        public String getOtpVerified() {
            return otpVerified;
        }

        public void setOtpVerified(String otpVerified) {
            this.otpVerified = otpVerified;
        }

        public String getRiskLevel() {
            return riskLevel;
        }

        public void setRiskLevel(String riskLevel) {
            this.riskLevel = riskLevel;
        }

        public String getRiskReasonCode() {
            return riskReasonCode;
        }

        public void setRiskReasonCode(String riskReasonCode) {
            this.riskReasonCode = riskReasonCode;
        }

        public String getBiometricMatched() {
            return biometricMatched;
        }

        public void setBiometricMatched(String biometricMatched) {
            this.biometricMatched = biometricMatched;
        }

        public String getBiometricResultCode() {
            return biometricResultCode;
        }

        public void setBiometricResultCode(String biometricResultCode) {
            this.biometricResultCode = biometricResultCode;
        }
    }

    public static class Card {
        @NotBlank
        private String maskedCardReference = "/maskedCardReference";

        public String getMaskedCardReference() {
            return maskedCardReference;
        }

        public void setMaskedCardReference(String maskedCardReference) {
            this.maskedCardReference = maskedCardReference;
        }
    }

    public static class Balance {
        @NotBlank
        private String maskedAccountNumber = "/maskedAccountNumber";

        @NotBlank
        private String availableBalance = "/availableBalance";

        @NotBlank
        private String ledgerBalance = "/ledgerBalance";

        @NotBlank
        private String currency = "/currency";

        public String getMaskedAccountNumber() {
            return maskedAccountNumber;
        }

        public void setMaskedAccountNumber(String maskedAccountNumber) {
            this.maskedAccountNumber = maskedAccountNumber;
        }

        public String getAvailableBalance() {
            return availableBalance;
        }

        public void setAvailableBalance(String availableBalance) {
            this.availableBalance = availableBalance;
        }

        public String getLedgerBalance() {
            return ledgerBalance;
        }

        public void setLedgerBalance(String ledgerBalance) {
            this.ledgerBalance = ledgerBalance;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }
    }

    public static class Loan {
        @NotBlank
        private String maskedLoanAccountNumber = "/maskedLoanAccountNumber";

        @NotBlank
        private String productName = "/productName";

        @NotBlank
        private String outstandingPrincipal = "/outstandingPrincipal";

        @NotBlank
        private String nextEmiAmount = "/nextEmiAmount";

        @NotBlank
        private String nextDueDate = "/nextDueDate";

        @NotBlank
        private String nextDueDateFormat = "yyyy-MM-dd";

        @NotBlank
        private String currency = "/currency";

        public String getMaskedLoanAccountNumber() {
            return maskedLoanAccountNumber;
        }

        public void setMaskedLoanAccountNumber(String maskedLoanAccountNumber) {
            this.maskedLoanAccountNumber = maskedLoanAccountNumber;
        }

        public String getProductName() {
            return productName;
        }

        public void setProductName(String productName) {
            this.productName = productName;
        }

        public String getOutstandingPrincipal() {
            return outstandingPrincipal;
        }

        public void setOutstandingPrincipal(String outstandingPrincipal) {
            this.outstandingPrincipal = outstandingPrincipal;
        }

        public String getNextEmiAmount() {
            return nextEmiAmount;
        }

        public void setNextEmiAmount(String nextEmiAmount) {
            this.nextEmiAmount = nextEmiAmount;
        }

        public String getNextDueDate() {
            return nextDueDate;
        }

        public void setNextDueDate(String nextDueDate) {
            this.nextDueDate = nextDueDate;
        }

        public String getNextDueDateFormat() {
            return nextDueDateFormat;
        }

        public void setNextDueDateFormat(String nextDueDateFormat) {
            this.nextDueDateFormat = nextDueDateFormat;
        }

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }
    }
}
