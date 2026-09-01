package com.holos.devtools;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Profiles;

/**
 * Real dev-only default encryption keys for the {@code demo-seed} profile, so
 * {@code SPRING_PROFILES_ACTIVE=demo-seed mvn spring-boot:run} works standalone -- without this,
 * {@link DemoDataSeeder} crashed the whole application on startup
 * ({@code CredentialEncryptionUnavailableException}, since {@code TenantTelephonyCredentialService
 * .connect} refuses to store a real-shaped secret in plaintext) the moment a caller ran the
 * profile without separately exporting {@code PROVIDER_CREDENTIAL_ENCRYPTION_KEY}/
 * {@code TRANSCRIPT_ENCRYPTION_KEY} themselves, which is not documented anywhere as a
 * prerequisite for this profile and defeats the point of a one-command demo seed.
 *
 * <p>An {@link EnvironmentPostProcessor} is the earliest hook Spring Boot offers -- it runs before
 * any bean is created, including {@code ProviderCredentialsValidator}'s own boot-time check, so
 * setting the system property here is guaranteed early enough regardless of bean creation order.
 * Registered in both {@code META-INF/spring/org.springframework.boot.env.EnvironmentPostProcessor
 * .imports} (the modern, documented-correct mechanism) and {@code META-INF/spring.factories} (the
 * classic one) -- confirmed live, with a temporary diagnostic log, that only the latter actually
 * gets invoked under this project's {@code mvn spring-boot:run} setup; kept both since the imports
 * file costs nothing to leave in place and is correct per Spring Boot's own docs.
 *
 * <p>Uses {@code System.setProperty} (which
 * {@link com.holos.provider.telephony.EncryptedCredentialConverter}/
 * {@link com.holos.sessions.RedactedTextEncryptionConverter} both already fall back to when the
 * real environment variable is unset) rather than mutating Spring's own property sources, and only
 * ever fills a gap -- an operator's real exported env var always wins, checked first.
 *
 * <p>These are the same fixed, well-known, committed-to-source-control dev keys this project's own
 * README/.claude tooling already uses for local runs -- never used outside the {@code demo-seed}
 * profile, and {@code demo-seed} itself can never touch a real deployment (see
 * {@link DemoDataSeeder}'s own javadoc).
 */
public class DemoSeedEncryptionKeysEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String PROVIDER_KEY = "PROVIDER_CREDENTIAL_ENCRYPTION_KEY";
    private static final String TRANSCRIPT_KEY = "TRANSCRIPT_ENCRYPTION_KEY";
    // 32 bytes of "dev-only-key-not-for-production!" / a fixed random 32-byte key, base64-encoded --
    // valid AES-256 key lengths (16/24/32 bytes decoded), never used for anything but local demo data.
    private static final String PROVIDER_KEY_DEFAULT = "ZGV2LW9ubHkta2V5LW5vdC1mb3ItcHJvZHVjdGlvbiE=";
    private static final String TRANSCRIPT_KEY_DEFAULT = "N6yArx7dCv467MLv4v2JWp4N/pCU68uwbGtX/AumeFs=";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!environment.acceptsProfiles(Profiles.of("demo-seed"))) {
            return;
        }
        fillIfUnset(PROVIDER_KEY, PROVIDER_KEY_DEFAULT);
        fillIfUnset(TRANSCRIPT_KEY, TRANSCRIPT_KEY_DEFAULT);
    }

    private void fillIfUnset(String name, String defaultValue) {
        String existing = System.getenv(name);
        if ((existing == null || existing.isBlank()) && System.getProperty(name, "").isBlank()) {
            System.setProperty(name, defaultValue);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
