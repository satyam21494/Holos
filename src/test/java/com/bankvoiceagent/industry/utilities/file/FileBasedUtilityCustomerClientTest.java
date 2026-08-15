package com.bankvoiceagent.industry.utilities.file;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bankvoiceagent.industry.utilities.UtilityAccount;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileBasedUtilityCustomerClientTest {

    private static final String HEADER =
            "customerReference,accountNumber,meterId,servicePointId,active,lastReadingValue,lastReadingDate";

    @TempDir
    Path root;

    private FileUtilityProperties properties;
    private FileBasedUtilityCustomerClient client;

    @BeforeEach
    void setUp() {
        properties = new FileUtilityProperties();
        properties.setRootDirectory(root.toString());
        client = new FileBasedUtilityCustomerClient(properties);
    }

    @Test
    void readsAnAccountFromTheTenantSnapshot() throws IOException {
        writeSnapshot("metro-power", HEADER,
                "CUST-1,900012345678,MTR-7,SP-9,true,48250,2026-07-01");

        UtilityAccount account = client.findAccount("metro-power", "CUST-1").orElseThrow();

        assertThat(account.meterId()).isEqualTo("MTR-7");
        assertThat(account.serviceAddressReference()).isEqualTo("SP-9");
        assertThat(account.active()).isTrue();
        assertThat(account.accountNumberMasked()).isEqualTo("****5678").doesNotContain("900012345678");
    }

    @Test
    void oneTenantsSnapshotIsNeverVisibleToAnother() throws IOException {
        writeSnapshot("metro-power", HEADER, "CUST-1,9000,MTR-7,SP-9,true,48250,2026-07-01");
        writeSnapshot("rival-power", HEADER, "CUST-2,8000,MTR-2,SP-2,true,100,2026-07-01");

        assertThat(client.findAccount("rival-power", "CUST-1")).isEmpty();
        assertThat(client.findAccount("metro-power", "CUST-1")).isPresent();
    }

    @Test
    void refusesToServeAStaleSnapshot() throws IOException {
        // Quoting a three-week-old reading as current produces a wrong validation and a wrong bill.
        Path file = writeSnapshot("metro-power", HEADER, "CUST-1,9000,MTR-7,SP-9,true,48250,2026-07-01");
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().minus(Duration.ofDays(21))));

        assertThat(client.findAccount("metro-power", "CUST-1")).isEmpty();
    }

    @Test
    void servesASnapshotInsideTheAgeLimit() throws IOException {
        Path file = writeSnapshot("metro-power", HEADER, "CUST-1,9000,MTR-7,SP-9,true,48250,2026-07-01");
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().minus(Duration.ofHours(12))));

        assertThat(client.findAccount("metro-power", "CUST-1")).isPresent();
    }

    @Test
    void aMissingSnapshotIsAbsentRatherThanAnError() {
        assertThat(client.findAccount("never-exported", "CUST-1")).isEmpty();
    }

    @Test
    void oneMalformedRowDoesNotTakeOutTheRestOfTheExport() throws IOException {
        writeSnapshot("metro-power", HEADER,
                "broken-row",
                "CUST-1,9000,MTR-7,SP-9,true,48250,2026-07-01");

        assertThat(client.findAccount("metro-power", "CUST-1")).isPresent();
    }

    @Test
    void handlesQuotedCellsAsUtilityExportsEmitThem() throws IOException {
        writeSnapshot("metro-power", HEADER,
                "\"CUST-1\",\"900012345678\",\"MTR-7\",\"SP-9\",\"true\",\"48250\",\"2026-07-01\"");

        assertThat(client.findAccount("metro-power", "CUST-1").orElseThrow().meterId()).isEqualTo("MTR-7");
    }

    @Test
    void readsTheLastReadingForAMeter() throws IOException {
        writeSnapshot("metro-power", HEADER, "CUST-1,9000,MTR-7,SP-9,true,48250,2026-07-01");

        assertThat(client.lastReading("metro-power", "MTR-7")).isPresent()
                .get().extracting(reading -> reading.value()).isEqualTo(48250L);
    }

    @Test
    void queuesASubmittedReadingForCollection() throws IOException {
        writeSnapshot("metro-power", HEADER, "CUST-1,9000,MTR-7,SP-9,true,48250,2026-07-01");

        String reference = client.submitReading("metro-power", "MTR-7", 48900L);

        assertThat(reference).startsWith("flq_");
        Path outbound = root.resolve("metro-power").resolve("outbound");
        List<String> written = Files.readAllLines(outbound.toFile().listFiles()[0].toPath());
        assertThat(written.get(0)).isEqualTo("reference,meterId,readingValue,submittedAt");
        assertThat(written.get(1)).contains(reference).contains("MTR-7").contains("48900");
    }

    @Test
    void appendsFurtherSubmissionsRatherThanOverwriting() throws IOException {
        client.submitReading("metro-power", "MTR-7", 48900L);
        client.submitReading("metro-power", "MTR-8", 12300L);

        Path outbound = root.resolve("metro-power").resolve("outbound");
        List<String> written = Files.readAllLines(outbound.toFile().listFiles()[0].toPath());
        assertThat(written).hasSize(3); // header plus two submissions
    }

    @Test
    void submissionsAreWrittenUnderTheTenantsOwnDirectory() {
        client.submitReading("metro-power", "MTR-7", 48900L);

        assertThat(root.resolve("metro-power").resolve("outbound")).exists();
        assertThat(root.resolve("rival-power")).doesNotExist();
    }

    @Test
    void aTenantIdCannotEscapeItsOwnDirectory() {
        // Defence in depth: a stray separator must not read another tenant's export.
        assertThatThrownBy(() -> client.findAccount("../../etc", "CUST-1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.findAccount("", "CUST-1"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anUnwritableOutboundDirectoryFailsLoudly() {
        // Losing a customer's reading silently is worse than handing the call to a person.
        properties.setRootDirectory(root.resolve("accounts.csv").toString());
        try {
            Files.writeString(root.resolve("accounts.csv"), "not a directory");
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        assertThatThrownBy(() -> client.submitReading("metro-power", "MTR-7", 48900L))
                .isInstanceOf(UncheckedIOException.class);
    }

    private Path writeSnapshot(String tenantId, String... lines) throws IOException {
        Path directory = root.resolve(tenantId);
        Files.createDirectories(directory);
        Path file = directory.resolve("accounts.csv");
        Files.write(file, List.of(lines), StandardCharsets.UTF_8);
        return file;
    }
}
