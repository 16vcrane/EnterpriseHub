package com.enterprisehub.common.web;

import com.enterprisehub.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;

public final class ApiResponseBuilder {

    private ApiResponseBuilder() {
    }

    public static <T> ApiResponse<T> success(T data, HttpServletRequest request) {
        return ApiResponse.success(data, traceId(request));
    }

    private static String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(TraceId.REQUEST_ATTRIBUTE);
        return value == null ? null : value.toString();
    }
}
