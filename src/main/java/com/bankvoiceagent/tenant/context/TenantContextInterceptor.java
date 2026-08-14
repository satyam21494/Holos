package com.bankvoiceagent.tenant.context;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Binds tenant context for every route carrying a {@code {tenantId}} path variable, before the
 * controller runs. Central enforcement means a new tenant-scoped controller cannot accidentally
 * skip the entitlement check.
 */
@Component
public class TenantContextInterceptor implements HandlerInterceptor {

    static final String TENANT_PATH_VARIABLE = "tenantId";

    private final TenantAccessResolver tenantAccessResolver;

    public TenantContextInterceptor(TenantAccessResolver tenantAccessResolver) {
        this.tenantAccessResolver = tenantAccessResolver;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String requestedTenantId = pathTenantId(request);
        if (requestedTenantId != null) {
            TenantContextHolder.set(tenantAccessResolver.resolve(requestedTenantId));
        }
        return true;
    }

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception exception
    ) {
        TenantContextHolder.clear();
    }

    @SuppressWarnings("unchecked")
    private String pathTenantId(HttpServletRequest request) {
        Object attribute = request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);
        if (attribute instanceof Map<?, ?> variables) {
            Object value = ((Map<String, String>) variables).get(TENANT_PATH_VARIABLE);
            return value == null ? null : String.valueOf(value);
        }
        return null;
    }
}
