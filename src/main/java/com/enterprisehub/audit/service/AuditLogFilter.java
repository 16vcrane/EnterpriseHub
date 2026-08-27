package com.enterprisehub.audit.service;

import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.common.web.TraceId;
import com.enterprisehub.security.principal.UserPrincipal;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Profile("!local")
public class AuditLogFilter extends OncePerRequestFilter {

    private final AuditLogApplicationService auditLogService;

    public AuditLogFilter(AuditLogApplicationService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        String path = request.getRequestURI();
        return !("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method))
                || path.startsWith("/actuator")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            try {
                RequestMetadata metadata = RequestMetadata.from(request);
                auditLogService.recordHttp(
                        currentUser(),
                        traceId(request),
                        metadata.operation(),
                        metadata.module(),
                        metadata.resourceType(),
                        metadata.resourceId(),
                        request.getMethod(),
                        request.getRequestURI(),
                        request.getRemoteAddr(),
                        response.getStatus()
                );
            } catch (RuntimeException ignored) {
                // Auditing must not change the outcome of the business request.
            }
        }
    }

    private CurrentUser currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal
                ? principal.currentUser()
                : null;
    }

    private String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(TraceId.REQUEST_ATTRIBUTE);
        return value == null ? null : value.toString();
    }

    private record RequestMetadata(String operation, String module, String resourceType, String resourceId) {

        private static RequestMetadata from(HttpServletRequest request) {
            String[] segments = request.getRequestURI().split("/");
            String module = segments.length > 3 && !segments[3].isBlank() ? segments[3] : "api";
            String resourceId = segments.length > 4 && segments[4].matches("\\d+") ? segments[4] : null;
            String operation = operation(request.getMethod(), module, request.getRequestURI());
            return new RequestMetadata(operation, module.toUpperCase(Locale.ROOT), module, resourceId);
        }

        private static String operation(String method, String module, String path) {
            if ("auth".equals(module) && path.endsWith("/login")) {
                return "LOGIN";
            }
            if ("auth".equals(module) && path.endsWith("/logout")) {
                return "LOGOUT";
            }
            return method + "_" + module.toUpperCase(Locale.ROOT);
        }
    }
}
