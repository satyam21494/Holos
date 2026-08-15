package com.bankvoiceagent.industry.utilities.file;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the file-based utility adapter.
 *
 * <p>This exists because most distribution companies do not have an API to integrate with. An
 * audited Indian case had 74% of HT consumers still billed on a legacy in-house system. A nightly
 * CSV over SFTP, or a read-only export, is something utility IT grants far more readily than API
 * access — and for a first pilot, an integration that can actually be approved beats a better one
 * that cannot.
 */
@ConfigurationProperties(prefix = "agent.utilities.file")
public class FileUtilityProperties {

    /** Root directory holding one sub-directory per tenant. */
    private String rootDirectory = "";

    /** Snapshot file name inside each tenant directory. */
    private String accountsFile = "accounts.csv";

    /** Directory, inside the tenant directory, where submissions are written for collection. */
    private String outboundDirectory = "outbound";

    /**
     * How old a snapshot may be before it is refused.
     *
     * <p>A stale export served confidently is worse than no answer: quoting a meter reading from
     * three weeks ago as if it were current produces a wrong validation and a wrong bill. Past this
     * age the adapter reports nothing and the workflow hands to a person.
     */
    private Duration maximumSnapshotAge = Duration.ofHours(36);

    public String getRootDirectory() {
        return rootDirectory;
    }

    public void setRootDirectory(String rootDirectory) {
        this.rootDirectory = rootDirectory;
    }

    public String getAccountsFile() {
        return accountsFile;
    }

    public void setAccountsFile(String accountsFile) {
        this.accountsFile = accountsFile;
    }

    public String getOutboundDirectory() {
        return outboundDirectory;
    }

    public void setOutboundDirectory(String outboundDirectory) {
        this.outboundDirectory = outboundDirectory;
    }

    public Duration getMaximumSnapshotAge() {
        return maximumSnapshotAge;
    }

    public void setMaximumSnapshotAge(Duration maximumSnapshotAge) {
        this.maximumSnapshotAge = maximumSnapshotAge;
    }
}
