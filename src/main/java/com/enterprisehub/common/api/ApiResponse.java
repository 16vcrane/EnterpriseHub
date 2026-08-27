package com.enterprisehub.common.api;

import com.enterprisehub.common.exception.ErrorCode;

public record ApiResponse<T>(String code, String message, T data, String traceId) {

    public static <T> ApiResponse<T> success(T data, String traceId) {
        return new ApiResponse<>("0", "success", data, traceId);
    }

    public static <T> ApiResponse<T> failure(ErrorCode errorCode, String message, String traceId) {
        return new ApiResponse<>(errorCode.code(), message, null, traceId);
    }
}

