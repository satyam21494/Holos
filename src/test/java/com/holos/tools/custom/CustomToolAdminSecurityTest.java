package com.holos.tools.custom;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "agent.security.enabled=true")
@AutoConfigureMockMvc
class CustomToolAdminSecurityTest {
    @Autowired MockMvc mvc;
    private OAuth2AuthenticationToken principal(String role) {
        var user = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_" + role)), Map.of("sub", "tester@example.com"), "sub");
        return new OAuth2AuthenticationToken(user, user.getAuthorities(), "acme-bank");
    }
    @Test void vaultAndActivityRequireTenantAdminAndTenantOwnership() throws Exception {
        for (String path : List.of("/custom-tools", "/custom-tools/credentials", "/custom-tools/activity")) {
            mvc.perform(get("/api/v1/tenants/acme-bank" + path).with(authentication(principal("SUPPORT_AGENT"))))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/v1/tenants/acme-bank" + path).with(authentication(principal("TENANT_ADMIN"))))
                    .andExpect(status().isOk());
            mvc.perform(get("/api/v1/tenants/other" + path).with(authentication(principal("TENANT_ADMIN"))))
                    .andExpect(status().isForbidden());
        }
    }
}
