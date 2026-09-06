package com.holos.tools.custom;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.industry.IndustryType;
import com.holos.tenant.TenantOnboardingRequest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * {@code acme-bank} must actually be onboarded before any of this fires — {@link
 * com.holos.tenant.context.TenantAccessResolver#resolve} requires the requested tenant to be a
 * real, active tenant (via {@code TenantOnboardingService#requireActive}) before it ever reaches a
 * role check, the same order {@code TenantRoleEnforcementTest} already exercises: an unresolvable
 * tenant fails closed with a 400 from {@code TenantAccessResolver}'s own "there is no default
 * tenant" contract, not a 403 — testing role enforcement against a tenant that was never created
 * conflates the two and fails for the wrong reason.
 */
@SpringBootTest(properties = "agent.security.enabled=true")
@AutoConfigureMockMvc
class CustomToolAdminSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;

    private OAuth2AuthenticationToken principal(String role) {
        var user = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_" + role)), Map.of("sub", "tester@example.com"), "sub");
        return new OAuth2AuthenticationToken(user, user.getAuthorities(), "acme-bank");
    }

    @Test void vaultAndActivityRequireTenantAdminAndTenantOwnership() throws Exception {
        mvc.perform(post("/api/v1/platform/tenants")
                        .with(httpBasic("admin", "admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TenantOnboardingRequest(
                                "acme-bank", "Acme Bank", IndustryType.FINANCIAL_SERVICES, null, null,
                                "owner@acme-bank.example", null, null))))
                .andExpect(status().isCreated());

        for (String path : List.of("/custom-tools", "/custom-tools/credentials", "/custom-tools/activity")) {
            mvc.perform(get("/api/v1/tenants/acme-bank" + path).with(authentication(principal("SUPPORT_AGENT"))))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/tenants/acme-bank" + path).with(authentication(principal("TENANT_ADMIN"))))
                    .andExpect(status().isOk());
            // "other" is deliberately never onboarded -- TenantAccessResolver rejects this purely on
            // the registrationId ("acme-bank") vs requested-tenant ("other") mismatch, before it
            // would ever need to look "other" up, so this proves cross-tenant denial specifically.
            mvc.perform(get("/api/v1/tenants/other" + path).with(authentication(principal("TENANT_ADMIN"))))
                    .andExpect(status().isForbidden());
        }
    }
}
