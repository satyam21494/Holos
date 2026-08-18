package com.holos.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class JwtRoleAuthoritiesConverterTest {

    private final JwtRoleAuthoritiesConverter converter = new JwtRoleAuthoritiesConverter("roles");

    @Test
    void mapsAListClaimToRoleAuthorities() {
        Jwt jwt = jwt(Map.of("roles", List.of("TENANT_ADMIN", "AGENT_DESIGNER")));

        var authorities = converter.convert(jwt).stream().map(Object::toString).toList();

        assertThat(authorities).contains("ROLE_TENANT_ADMIN", "ROLE_AGENT_DESIGNER");
    }

    @Test
    void mapsASingleStringClaimToOneRoleAuthority() {
        Jwt jwt = jwt(Map.of("roles", "tenant_admin"));

        var authorities = converter.convert(jwt).stream().map(Object::toString).toList();

        assertThat(authorities).containsExactly("ROLE_TENANT_ADMIN");
    }

    @Test
    void preservesTheDefaultScopeBasedAuthoritiesAlongsideRoles() {
        Jwt jwt = jwt(Map.of("roles", List.of("TENANT_ADMIN"), "scope", "read write"));

        var authorities = converter.convert(jwt).stream().map(Object::toString).toList();

        assertThat(authorities).contains("ROLE_TENANT_ADMIN", "SCOPE_read", "SCOPE_write");
    }

    @Test
    void aMissingRolesClaimProducesNoRoleAuthorities() {
        Jwt jwt = jwt(Map.of("scope", "read"));

        var authorities = converter.convert(jwt).stream().map(Object::toString).toList();

        assertThat(authorities).containsExactly("SCOPE_read");
    }

    private Jwt jwt(Map<String, Object> claims) {
        return Jwt.withTokenValue("fake-token")
                .header("alg", "none")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claims(c -> c.putAll(claims))
                .build();
    }
}
