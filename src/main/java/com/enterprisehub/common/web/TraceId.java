package com.enterprisehub.common.web;

public final class TraceId {

    public static final String HEADER_NAME = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";
    public static final String REQUEST_ATTRIBUTE = TraceId.class.getName() + ".value";

    private TraceId() {
    }
}

