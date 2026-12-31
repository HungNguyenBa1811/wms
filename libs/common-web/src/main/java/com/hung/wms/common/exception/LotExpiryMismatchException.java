package com.hung.wms.common.exception;

import java.time.LocalDate;

public class LotExpiryMismatchException extends InvalidStateException {
    /** The date is the one already in stock, null for a lot without an expiry date. */
    public LotExpiryMismatchException(String lotNumber, String productId, LocalDate inStock) {
        super(inStock == null ? "lot.withoutExpiry" : "lot.expiryMismatch", null, args(lotNumber, productId, inStock));
    }

    private static Object[] args(String lotNumber, String productId, LocalDate inStock) {
        return inStock == null
                ? new Object[]{lotNumber, productId}
                : new Object[]{lotNumber, productId, inStock.toString()};
    }
}
