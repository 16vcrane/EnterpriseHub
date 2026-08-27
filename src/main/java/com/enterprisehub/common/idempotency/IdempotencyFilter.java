package com.enterprisehub.common.idempotency;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.TraceId;
import com.enterprisehub.security.principal.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

@Component
@Profile("!local")
public class IdempotencyFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "Idempotency-Key";

    private final IdempotencyStore idempotencyStore;
    private final ObjectMapper objectMapper;

    public IdempotencyFilter(IdempotencyStore idempotencyStore, ObjectMapper objectMapper) {
        this.idempotencyStore = idempotencyStore;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !isWriteMethod(request.getMethod()) || request.getHeader(HEADER_NAME) == null;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        UserPrincipal principal = currentPrincipal();
        if (principal == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String key;
        try {
            key = IdempotencyKey.redisKey(
                    principal.currentUser().id(),
                    request.getMethod(),
                    request.getRequestURI(),
                    request.getHeader(HEADER_NAME)
            );
        } catch (RuntimeException exception) {
            writeFailure(response, ErrorCode.VALIDATION_ERROR, exception.getMessage(), request);
            return;
        }

        IdempotencySnapshot existing = idempotencyStore.begin(key);
        if (existing != null) {
            if (existing.processing()) {
                writeFailure(response, ErrorCode.BUSINESS_CONFLICT, "request with this Idempotency-Key is processing", request);
            } else {
                replay(response, existing);
            }
            return;
        }

        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        try {
            filterChain.doFilter(request, wrappedResponse);
            if (wrappedResponse.getStatus() >= 500) {
                idempotencyStore.clear(key);
            } else {
                idempotencyStore.complete(
                        key,
                        wrappedResponse.getStatus(),
                        wrappedResponse.getContentType(),
                        new String(wrappedResponse.getContentAsByteArray(), StandardCharsets.UTF_8)
                );
            }
        } catch (Exception exception) {
            idempotencyStore.clear(key);
            throw exception;
        } finally {
            wrappedResponse.copyBodyToResponse();
        }
    }

    private UserPrincipal currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof UserPrincipal principal ? principal : null;
    }

    private boolean isWriteMethod(String method) {
        return HttpMethod.POST.matches(method)
                || HttpMethod.PUT.matches(method)
                || HttpMethod.PATCH.matches(method)
                || HttpMethod.DELETE.matches(method);
    }

    private void replay(HttpServletResponse response, IdempotencySnapshot snapshot) throws IOException {
        response.setStatus(snapshot.status());
        if (snapshot.contentType() != null) {
            response.setContentType(snapshot.contentType());
        }
        response.getOutputStream().write(snapshot.body().getBytes(StandardCharsets.UTF_8));
    }

    private void writeFailure(
            HttpServletResponse response,
            ErrorCode errorCode,
            String message,
            HttpServletRequest request
    ) throws IOException {
        Object traceId = request.getAttribute(TraceId.REQUEST_ATTRIBUTE);
        response.setStatus(errorCode.httpStatus().value());
        response.setContentType("application/json");
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(
                response.getOutputStream(),
                ApiResponse.failure(errorCode, message, traceId == null ? null : traceId.toString())
        );
    }
}
