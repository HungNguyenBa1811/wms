package com.hung.wms.report.enums;

import java.time.LocalDate;

public enum ExpiryBucket {
    EXPIRED,
    WITHIN_30_DAYS,
    WITHIN_60_DAYS,
    WITHIN_90_DAYS,
    LATER,
    NO_EXPIRY;

    // A lot can still be used on its expiry date
    public static ExpiryBucket of(LocalDate expiryDate, LocalDate today) {
        if (expiryDate == null) return NO_EXPIRY;
        if (expiryDate.isBefore(today)) return EXPIRED;
        if (!expiryDate.isAfter(today.plusDays(30))) return WITHIN_30_DAYS;
        if (!expiryDate.isAfter(today.plusDays(60))) return WITHIN_60_DAYS;
        if (!expiryDate.isAfter(today.plusDays(90))) return WITHIN_90_DAYS;
        return LATER;
    }
}
