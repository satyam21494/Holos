package com.holos.security.sso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.holos.security.rbac.TenantUserRoleAssignmentRepository;
import com.holos.security.rbac.TenantUserRoleAssignmentService;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.transaction.annotation.Transactional;

/**
 * Against a fake delegate that never makes a real userinfo HTTP call (see this class's own
 * package-private test constructor) -- the real role-resolution logic
 * ({@link TenantUserRoleAssignmentService}) runs for real against a real database.
 */
@SpringBootTest
@Transactional
class TenantRoleOidcUserServiceTest {

    @Autowired
    private TenantUserRoleAssignmentService roleAssignmentService;

    @Autowired
    private TenantUserRoleAssignmentRepository roleAssignmentRepository;

    @Test
    void theFirstLoginForATenantBootstrapsTenantAdmin() {
        TenantRoleOidcUserService service = new TenantRoleOidcUserService(
                roleAssignmentService, request -> fakeOidcUser("first@example.com"));

        OidcUser user = service.loadUser(oidcUserRequest("sso-oidc-svc-bootstrap"));

        assertThat(user.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_TENANT_ADMIN");
        assertThat(roleAssignmentRepository.findByTenantIdAndSubject("sso-oidc-svc-bootstrap", "first@example.com"))
                .isPresent();
    }

    @Test
    void aSecondUnrecognizedSubjectIsDeniedRatherThanGrantedARole() {
        TenantRoleOidcUserService adminService = new TenantRoleOidcUserService(
                roleAssignmentService, request -> fakeOidcUser("admin@example.com"));
        adminService.loadUser(oidcUserRequest("sso-oidc-svc-deny"));

        TenantRoleOidcUserService strangerService = new TenantRoleOidcUserService(
                roleAssignmentService, request -> fakeOidcUser("stranger@example.com"));

        assertThatThrownBy(() -> strangerService.loadUser(oidcUserRequest("sso-oidc-svc-deny")))
                .isInstanceOf(OAuth2AuthenticationException.class);
    }

    @Test
    void anExplicitlyAssignedAgentDesignerIsGrantedThatRoleNotTenantAdmin() {
        TenantRoleOidcUserService adminService = new TenantRoleOidcUserService(
                roleAssignmentService, request -> fakeOidcUser("admin2@example.com"));
        adminService.loadUser(oidcUserRequest("sso-oidc-svc-designer"));
        roleAssignmentService.assign("sso-oidc-svc-designer", "designer@example.com", com.holos.security.rbac.TenantRole.AGENT_DESIGNER);

        TenantRoleOidcUserService designerService = new TenantRoleOidcUserService(
                roleAssignmentService, request -> fakeOidcUser("designer@example.com"));
        OidcUser user = designerService.loadUser(oidcUserRequest("sso-oidc-svc-designer"));

        assertThat(user.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_AGENT_DESIGNER");
    }

    private OidcUser fakeOidcUser(String email) {
        OidcIdToken idToken = OidcIdToken.withTokenValue("fake-id-token")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("sub", "sub-" + email)
                .claim("email", email)
                .build();
        return new DefaultOidcUser(java.util.List.of(), idToken);
    }

    private OidcUserRequest oidcUserRequest(String tenantId) {
        ClientRegistration registration = ClientRegistration.withRegistrationId(tenantId)
                .clientId("client-x")
                .clientSecret("secret-x")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .authorizationUri("https://idp.example.com/authorize")
                .tokenUri("https://idp.example.com/token")
                .build();
        OAuth2AccessToken accessToken = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER, "fake-access-token", Instant.now(), Instant.now().plusSeconds(300));
        OidcIdToken idToken = OidcIdToken.withTokenValue("fake-id-token")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("sub", "fake-sub")
                .build();
        return new OidcUserRequest(registration, accessToken, idToken, Map.of());
    }
}
