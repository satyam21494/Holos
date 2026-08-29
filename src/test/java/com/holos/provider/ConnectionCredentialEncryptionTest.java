package com.holos.provider;

import static org.assertj.core.api.Assertions.assertThat;

import com.holos.provider.calendar.CalendarConnection;
import com.holos.provider.calendar.CalendarConnectionRepository;
import com.holos.provider.calendar.CalendarProvider;
import com.holos.provider.crm.CrmConnection;
import com.holos.provider.crm.CrmConnectionRepository;
import com.holos.provider.crm.CrmProvider;
import com.holos.provider.datasource.DataSourceConnection;
import com.holos.provider.datasource.DataSourceConnectionRepository;
import com.holos.provider.datasource.DataSourceProvider;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * {@code CrmConnection}/{@code CalendarConnection}/{@code DataSourceConnection}.access_token and
 * secondary_credential were plaintext -- V49's own migration comment named this as an explicit
 * pre-launch gap for the latter two ("production deployments should encrypt these columns ...
 * before enabling live mode"); {@code crm_connection} (V26) never even had that caveat written
 * down. Closed by applying {@code EncryptedCredentialConverter} (already proven for
 * {@code TenantTelephonyCredential}) to all three, V54.
 *
 * <p>Queries the raw column via {@link JdbcTemplate}, bypassing Hibernate's own decrypt-on-read --
 * the only way to actually prove ciphertext reaches the database, not just that the round trip
 * through the entity happens to still work (which a bug that skipped encryption entirely would
 * also pass).
 */
@SpringBootTest
class ConnectionCredentialEncryptionTest {

    @Autowired
    private CrmConnectionRepository crmConnectionRepository;

    @Autowired
    private CalendarConnectionRepository calendarConnectionRepository;

    @Autowired
    private DataSourceConnectionRepository dataSourceConnectionRepository;

    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbcTemplate() {
        return new JdbcTemplate(dataSource);
    }

    @Test
    void crmConnectionAccessTokenAndSecondaryCredentialAreEncryptedAtRestNotPlaintext() {
        String plaintextToken = "1000.abcdef0123456789abcdef0123456789.plaintext-zoho-access-token";
        String plaintextSecondary = "leadsquared-secret-key-plaintext";
        crmConnectionRepository.save(new CrmConnection(
                "encryption-test-crm", CrmProvider.LEADSQUARED, plaintextToken, plaintextSecondary,
                "https://api-in21.leadsquared.com"));

        String rawToken = jdbcTemplate().queryForObject(
                "select access_token from crm_connection where tenant_id = ?",
                String.class, "encryption-test-crm");
        String rawSecondary = jdbcTemplate().queryForObject(
                "select secondary_credential from crm_connection where tenant_id = ?",
                String.class, "encryption-test-crm");

        assertThat(rawToken).startsWith("enc:v1:").doesNotContain(plaintextToken);
        assertThat(rawSecondary).startsWith("enc:v1:").doesNotContain(plaintextSecondary);

        // The real point: the app itself still reads the real plaintext back transparently --
        // this isn't a one-way hash, encryption round-trips.
        CrmConnection reloaded = crmConnectionRepository.findByTenantId("encryption-test-crm").orElseThrow();
        assertThat(reloaded.getAccessToken()).isEqualTo(plaintextToken);
        assertThat(reloaded.getSecondaryCredential()).isEqualTo(plaintextSecondary);
    }

    @Test
    void calendarConnectionAccessTokenIsEncryptedAtRestNotPlaintext() {
        String plaintextToken = "ya29.plaintext-google-calendar-oauth-token-abcdefghijklmnop";
        calendarConnectionRepository.save(new CalendarConnection(
                "encryption-test-calendar", CalendarProvider.GOOGLE_CALENDAR, plaintextToken, null, null));

        String rawToken = jdbcTemplate().queryForObject(
                "select access_token from calendar_connection where tenant_id = ?",
                String.class, "encryption-test-calendar");

        assertThat(rawToken).startsWith("enc:v1:").doesNotContain(plaintextToken);

        CalendarConnection reloaded = calendarConnectionRepository.findByTenantId("encryption-test-calendar")
                .orElseThrow();
        assertThat(reloaded.getAccessToken()).isEqualTo(plaintextToken);
    }

    @Test
    void dataSourceConnectionAccessTokenIsEncryptedAtRestNotPlaintext() {
        String plaintextToken = "plaintext-notion-integration-token-secret-abcdefghijklmnop";
        dataSourceConnectionRepository.save(new DataSourceConnection(
                "encryption-test-datasource", "primary-notion", DataSourceProvider.NOTION, plaintextToken,
                null, null, null, true));

        String rawToken = jdbcTemplate().queryForObject(
                "select access_token from data_source_connection where tenant_id = ? and name = ?",
                String.class, "encryption-test-datasource", "primary-notion");

        assertThat(rawToken).startsWith("enc:v1:").doesNotContain(plaintextToken);

        DataSourceConnection reloaded = dataSourceConnectionRepository
                .findByTenantIdAndName("encryption-test-datasource", "primary-notion")
                .orElseThrow();
        assertThat(reloaded.getAccessToken()).isEqualTo(plaintextToken);
    }
}
