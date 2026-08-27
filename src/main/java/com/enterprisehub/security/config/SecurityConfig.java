package com.enterprisehub.security.config;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.audit.service.AuditLogFilter;
import com.enterprisehub.common.idempotency.IdempotencyFilter;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.TraceId;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.enterprisehub.security.auth.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final ObjectMapper objectMapper;
    private final ObjectProvider<JwtAuthenticationFilter> jwtAuthenticationFilter;
    private final ObjectProvider<IdempotencyFilter> idempotencyFilter;
    private final ObjectProvider<AuditLogFilter> auditLogFilter;

    public SecurityConfig(
            ObjectMapper objectMapper,
            ObjectProvider<JwtAuthenticationFilter> jwtAuthenticationFilter,
            ObjectProvider<IdempotencyFilter> idempotencyFilter,
            ObjectProvider<AuditLogFilter> auditLogFilter
    ) {
        this.objectMapper = objectMapper;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.idempotencyFilter = idempotencyFilter;
        this.auditLogFilter = auditLogFilter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var security = http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint(authenticationEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler()))
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/actuator/prometheus",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/api/v1/auth/login",
                                "/api/v1/auth/refresh"
                        )
                        .permitAll()
                        .anyRequest().authenticated());
        JwtAuthenticationFilter filter = jwtAuthenticationFilter.getIfAvailable();
        if (filter != null) {
            security.addFilterBefore(filter, UsernamePasswordAuthenticationFilter.class);
        }
        IdempotencyFilter idempotency = idempotencyFilter.getIfAvailable();
        if (idempotency != null) {
            security.addFilterAfter(idempotency, JwtAuthenticationFilter.class);
        }
        AuditLogFilter audit = auditLogFilter.getIfAvailable();
        if (audit != null) {
            security.addFilterAfter(audit, IdempotencyFilter.class);
        }
        return security.build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @Profile("!local")
    FilterRegistrationBean<AuditLogFilter> auditLogFilterRegistration(AuditLogFilter filter) {
        FilterRegistrationBean<AuditLogFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    private AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, exception) -> writeFailure(
                response,
                ErrorCode.UNAUTHENTICATED,
                "authentication required",
                traceId(request)
        );
    }

    private AccessDeniedHandler accessDeniedHandler() {
        return (request, response, exception) -> writeFailure(
                response,
                ErrorCode.FORBIDDEN,
                "access denied",
                traceId(request)
        );
    }

    private void writeFailure(
            HttpServletResponse response,
            ErrorCode errorCode,
            String message,
            String traceId
    ) throws IOException {
        response.setStatus(errorCode.httpStatus().value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(), ApiResponse.failure(errorCode, message, traceId));
    }

    private String traceId(HttpServletRequest request) {
        Object traceId = request.getAttribute(TraceId.REQUEST_ATTRIBUTE);
        return traceId == null ? null : traceId.toString();
    }
}
