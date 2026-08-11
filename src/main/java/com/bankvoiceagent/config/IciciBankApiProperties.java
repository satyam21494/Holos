package com.bankvoiceagent.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.util.Locale;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "agent.bank-api.icici")
public class IciciBankApiProperties {

    @Valid
    private final Crypto crypto = new Crypto();

    @Valid
    private final Services services = new Services();

    @Valid
    private final Defaults defaults = new Defaults();

    @Valid
    private final ResponseMapping responseMapping = new ResponseMapping();

    @Valid
    private final SandboxCustomer sandboxCustomer = new SandboxCustomer();

    public Crypto getCrypto() {
        return crypto;
    }

    public Services getServices() {
        return services;
    }

    public Defaults getDefaults() {
        return defaults;
    }

    public ResponseMapping getResponseMapping() {
        return responseMapping;
    }

    public SandboxCustomer getSandboxCustomer() {
        return sandboxCustomer;
    }

    public void validateForUse() {
        if (!crypto.enabled) {
            if (!crypto.allowPlaintextResponse) {
                throw new IllegalStateException(
                        "ICICI_ALLOW_PLAINTEXT_RESPONSE must be true when ICICI_ENCRYPTION_ENABLED is false."
                );
            }
            return;
        }
        require(crypto.bankPublicCertificatePath, "ICICI_BANK_PUBLIC_CERTIFICATE_PATH");
        require(crypto.clientKeyStorePath, "ICICI_CLIENT_KEY_STORE_PATH");
        require(crypto.clientKeyStorePassword, "ICICI_CLIENT_KEY_STORE_PASSWORD");
    }

    private static void require(String value, String environmentVariable) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    environmentVariable + " is required when ICICI hybrid encryption is enabled."
            );
        }
    }

    public static class Crypto {
        private boolean enabled = true;
        private boolean allowPlaintextResponse = false;
        private String bankPublicCertificatePath = "";
        private String clientKeyStorePath = "";
        private String clientKeyStorePassword = "";
        private String clientKeyPassword = "";
        private String clientKeyStoreType = "PKCS12";
        private String clientKeyAlias = "";
        private String clientInfo = "";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isAllowPlaintextResponse() {
            return allowPlaintextResponse;
        }

        public void setAllowPlaintextResponse(boolean allowPlaintextResponse) {
            this.allowPlaintextResponse = allowPlaintextResponse;
        }

        public String getBankPublicCertificatePath() {
            return bankPublicCertificatePath;
        }

        public void setBankPublicCertificatePath(String bankPublicCertificatePath) {
            this.bankPublicCertificatePath = bankPublicCertificatePath;
        }

        public String getClientKeyStorePath() {
            return clientKeyStorePath;
        }

        public void setClientKeyStorePath(String clientKeyStorePath) {
            this.clientKeyStorePath = clientKeyStorePath;
        }

        public String getClientKeyStorePassword() {
            return clientKeyStorePassword;
        }

        public void setClientKeyStorePassword(String clientKeyStorePassword) {
            this.clientKeyStorePassword = clientKeyStorePassword;
        }

        public String getClientKeyPassword() {
            return clientKeyPassword;
        }

        public void setClientKeyPassword(String clientKeyPassword) {
            this.clientKeyPassword = clientKeyPassword;
        }

        public String getClientKeyStoreType() {
            return clientKeyStoreType;
        }

        public void setClientKeyStoreType(String clientKeyStoreType) {
            this.clientKeyStoreType = clientKeyStoreType;
        }

        public String getClientKeyAlias() {
            return clientKeyAlias;
        }

        public void setClientKeyAlias(String clientKeyAlias) {
            this.clientKeyAlias = clientKeyAlias;
        }

        public String getClientInfo() {
            return clientInfo;
        }

        public void setClientInfo(String clientInfo) {
            this.clientInfo = clientInfo;
        }
    }

    public static class Services {
        @NotBlank
        private String balance = "CheckBalance";

        @NotBlank
        private String cardBlock = "BlockCard";

        @NotBlank
        private String loanDetails = "GetLoanAccountDetails";

        public String getBalance() {
            return balance;
        }

        public void setBalance(String balance) {
            this.balance = balance;
        }

        public String getCardBlock() {
            return cardBlock;
        }

        public void setCardBlock(String cardBlock) {
            this.cardBlock = cardBlock;
        }

        public String getLoanDetails() {
            return loanDetails;
        }

        public void setLoanDetails(String loanDetails) {
            this.loanDetails = loanDetails;
        }
    }

    public static class Defaults {
        @NotBlank
        private String currency = "INR";

        @NotBlank
        private String debitAccountType = "DC";

        @NotBlank
        private String cardBlockMode = "Permanent";

        public String getCurrency() {
            return currency;
        }

        public void setCurrency(String currency) {
            this.currency = currency;
        }

        public String getDebitAccountType() {
            return debitAccountType;
        }

        public void setDebitAccountType(String debitAccountType) {
            this.debitAccountType = debitAccountType;
        }

        public String getCardBlockMode() {
            return cardBlockMode;
        }

        public void setCardBlockMode(String cardBlockMode) {
            this.cardBlockMode = cardBlockMode;
        }
    }

    public static class ResponseMapping {
        @Valid
        private final Card card = new Card();

        @Valid
        private final Balance balance = new Balance();

        @Valid
        private final Loan loan = new Loan();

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

    public static class Card {
        @NotBlank
        private String success = "/Success";

        @NotBlank
        private String code = "/Code";

        @NotBlank
        private String message = "/Message";

        public String getSuccess() {
            return success;
        }

        public void setSuccess(String success) {
            this.success = success;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    public static class Balance {
        @NotBlank
        private String availableBalance = "/Balance";

        public String getAvailableBalance() {
            return availableBalance;
        }

        public void setAvailableBalance(String availableBalance) {
            this.availableBalance = availableBalance;
        }
    }

    public static class Loan {
        @NotBlank
        private String productName = "/LoanDetails/0/ProductName";

        @NotBlank
        private String outstandingPrincipal = "/LoanDetails/0/OutstandingPrincipal";

        @NotBlank
        private String nextEmiAmount = "/LoanDetails/0/NextEmiAmount";

        @NotBlank
        private String nextDueDate = "/LoanDetails/0/NextDueDate";

        @NotBlank
        private String nextDueDateFormat = "yyyyMMdd";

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
    }

    public static class SandboxCustomer {
        private String customerId = "";
        private String mobileNumber = "";
        private String accountNumber = "";
        private String cardNumber = "";
        private String cardType = "DB";
        private String loanType = "HOME_LOAN";

        @Min(1)
        private int loanFsid = 22;

        private String loanNumber = "";

        public String getCustomerId() {
            return customerId;
        }

        public void setCustomerId(String customerId) {
            this.customerId = customerId;
        }

        public String getMobileNumber() {
            return mobileNumber;
        }

        public void setMobileNumber(String mobileNumber) {
            this.mobileNumber = mobileNumber;
        }

        public String getAccountNumber() {
            return accountNumber;
        }

        public void setAccountNumber(String accountNumber) {
            this.accountNumber = accountNumber;
        }

        public String getCardNumber() {
            return cardNumber;
        }

        public void setCardNumber(String cardNumber) {
            this.cardNumber = cardNumber;
        }

        public String getCardType() {
            return cardType;
        }

        public void setCardType(String cardType) {
            this.cardType = cardType;
        }

        public String getLoanType() {
            return loanType;
        }

        public void setLoanType(String loanType) {
            this.loanType = loanType;
        }

        public int getLoanFsid() {
            return loanFsid;
        }

        public void setLoanFsid(int loanFsid) {
            this.loanFsid = loanFsid;
        }

        public String getLoanNumber() {
            return loanNumber;
        }

        public void setLoanNumber(String loanNumber) {
            this.loanNumber = loanNumber;
        }

        public boolean matches(String requestedCustomerId) {
            return !customerId.isBlank() && customerId.equals(requestedCustomerId);
        }

        public boolean supportsLoanType(String requestedLoanType) {
            return loanType.equalsIgnoreCase(requestedLoanType);
        }

        public String normalizedLoanType() {
            return loanType.toUpperCase(Locale.ROOT);
        }
    }
}
