package com.enterprisehub.security.user.domain;

public enum DataScope {
    SELF,
    DEPARTMENT,
    ALL;

    public static DataScope max(DataScope left, DataScope right) {
        return left.rank() >= right.rank() ? left : right;
    }

    private int rank() {
        return switch (this) {
            case SELF -> 1;
            case DEPARTMENT -> 2;
            case ALL -> 3;
        };
    }
}
