package com.bankvoiceagent.industry.utilities.oracle;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the Oracle Utilities Customer Cloud Service adapter.
 *
 * <p><b>Endpoint paths</b> are Oracle's published REST paths and are safe defaults:
 * <a href="https://docs.oracle.com/en/industries/energy-water/framework/4.5.0.0.0/restapi/rest-endpoints.html">
 * Oracle Utilities REST API endpoints</a>.
 *
 * <p><b>JSON field names are deliberately configurable and are not guessed.</b> Oracle publishes the
 * endpoint paths but not the response schemas on those pages, and the payload also varies with an
 * implementation's configured business objects. Every field below is therefore a JSON pointer an
 * integrator sets once against their own instance, rather than a hardcoded assumption that would
 * silently read the wrong value. The defaults are plausible starting points, not verified mappings.
 */
@ConfigurationProperties(prefix = "agent.utilities.oracle")
public class OracleCcsProperties {

    /** Base URL of the Oracle instance, for example https://host:443 */
    private String baseUrl = "";

    /** OAuth2 bearer token or basic credential, supplied by secret reference. */
    private String accessToken = "";

    private Duration timeout = Duration.ofSeconds(6);

    private final Paths paths = new Paths();
    private final FieldMappings fields = new FieldMappings();

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public Duration getTimeout() {
        return timeout;
    }

    public void setTimeout(Duration timeout) {
        this.timeout = timeout;
    }

    public Paths getPaths() {
        return paths;
    }

    public FieldMappings getFields() {
        return fields;
    }

    /** Published Oracle REST paths. {@code {id}} is substituted at call time. */
    public static class Paths {
        private String account = "/spl/rest/apis/customer/v-model/accounts/{id}";
        private String servicePoint = "/spl/rest/apis/customer/v-model/servicePoints/{id}";
        private String personSearch = "/spl/rest/apis/cross/v-model/businessPersonQueries/personSearch";
        /** Cases are how a customer-reported problem is logged in CC&B. */
        private String cases = "/spl/rest/apis/customer/interactions/cases/";
        /** Usage transactions are the closest published path for submitted consumption. */
        private String usageTransactions = "/ouaf/rest/apis/meter/usage/usageTransactions/";
        /** Published bills path. */
        private String bills = "/spl/rest/apis/customer/financials/bills/{id}";

        public String getAccount() { return account; }
        public void setAccount(String account) { this.account = account; }
        public String getServicePoint() { return servicePoint; }
        public void setServicePoint(String servicePoint) { this.servicePoint = servicePoint; }
        public String getPersonSearch() { return personSearch; }
        public void setPersonSearch(String personSearch) { this.personSearch = personSearch; }
        public String getCases() { return cases; }
        public void setCases(String cases) { this.cases = cases; }
        public String getUsageTransactions() { return usageTransactions; }
        public void setUsageTransactions(String usageTransactions) { this.usageTransactions = usageTransactions; }
        public String getBills() { return bills; }
        public void setBills(String bills) { this.bills = bills; }
    }

    /** JSON pointers into the instance's responses. Set these against a real instance. */
    public static class FieldMappings {
        private String accountId = "/accountId";
        private String accountNumber = "/accountNumber";
        private String servicePointId = "/servicePointId";
        private String meterId = "/meterId";
        private String accountStatus = "/accountStatus";
        private String activeStatusValue = "ACTIVE";
        private String readingValue = "/measuredQuantity";
        private String readingDate = "/measurementDateTime";
        private String caseId = "/caseId";
        private String usageTransactionId = "/usageTransactionId";
        private String billId = "/billId";
        private String billAmount = "/currentAmount";
        private String billDate = "/billDate";
        private String billDueDate = "/dueDate";

        public String getAccountId() { return accountId; }
        public void setAccountId(String accountId) { this.accountId = accountId; }
        public String getAccountNumber() { return accountNumber; }
        public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
        public String getServicePointId() { return servicePointId; }
        public void setServicePointId(String servicePointId) { this.servicePointId = servicePointId; }
        public String getMeterId() { return meterId; }
        public void setMeterId(String meterId) { this.meterId = meterId; }
        public String getAccountStatus() { return accountStatus; }
        public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }
        public String getActiveStatusValue() { return activeStatusValue; }
        public void setActiveStatusValue(String activeStatusValue) { this.activeStatusValue = activeStatusValue; }
        public String getReadingValue() { return readingValue; }
        public void setReadingValue(String readingValue) { this.readingValue = readingValue; }
        public String getReadingDate() { return readingDate; }
        public void setReadingDate(String readingDate) { this.readingDate = readingDate; }
        public String getCaseId() { return caseId; }
        public void setCaseId(String caseId) { this.caseId = caseId; }
        public String getUsageTransactionId() { return usageTransactionId; }
        public void setUsageTransactionId(String usageTransactionId) { this.usageTransactionId = usageTransactionId; }
        public String getBillId() { return billId; }
        public void setBillId(String billId) { this.billId = billId; }
        public String getBillAmount() { return billAmount; }
        public void setBillAmount(String billAmount) { this.billAmount = billAmount; }
        public String getBillDate() { return billDate; }
        public void setBillDate(String billDate) { this.billDate = billDate; }
        public String getBillDueDate() { return billDueDate; }
        public void setBillDueDate(String billDueDate) { this.billDueDate = billDueDate; }
    }
}
