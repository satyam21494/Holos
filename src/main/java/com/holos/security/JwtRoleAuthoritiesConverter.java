package com.holos.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;

/**
 * Maps a configurable JWT claim (default {@code roles}) to {@code ROLE_*} authorities, in addition
 * to Spring's own default {@code scope}/{@code scp}-to-{@code SCOPE_*} mapping ({@link
 * JwtGrantedAuthoritiesConverter}) -- not instead of it, since replacing the default converter
 * would silently drop scope-based authorization for anything already relying on it.
 *
 * <p>Before this class existed, no converter mapped any JWT claim to a {@code ROLE_*} authority at
 * all: {@code SecurityConfig}'s {@code oauth2ResourceServer(...)} used {@code Customizer.withDefaults()},
 * which only ever produces {@code SCOPE_*} authorities. A bearer JWT could carry a real
 * {@code roles: ["TENANT_ADMIN"]} claim from a real IdP and it would still be rejected by every
 * {@code hasAnyRole(...)} check on {@code /api/v1/tenants/**} -- the JWT bearer path described in
 * {@code docs/production-readiness-delta.md} as how {@code TENANT_ADMIN}/{@code AGENT_DESIGNER}
 * "arrive" did not actually work.
 */
public class JwtRoleAuthoritiesConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    private final JwtGrantedAuthoritiesConverter scopeAuthoritiesConverter = new JwtGrantedAuthoritiesConverter();
    private final String rolesClaim;

    public JwtRoleAuthoritiesConverter(String rolesClaim) {
        this.rolesClaim = rolesClaim;
    }

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        List<GrantedAuthority> authorities = new ArrayList<>(scopeAuthoritiesConverter.convert(jwt));
        authorities.addAll(roleAuthorities(jwt));
        return authorities;
    }

    private List<GrantedAuthority> roleAuthorities(Jwt jwt) {
        Object claim = jwt.getClaim(rolesClaim);
        List<String> roleNames;
        if (claim instanceof Collection<?> values) {
            roleNames = values.stream().map(String::valueOf).toList();
        } else if (claim instanceof String single) {
            roleNames = List.of(single);
        } else {
            roleNames = List.of();
        }
        return roleNames.stream()
                .filter(name -> !name.isBlank())
                .map(name -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + name.trim().toUpperCase(Locale.ROOT)))
                .toList();
    }
}
