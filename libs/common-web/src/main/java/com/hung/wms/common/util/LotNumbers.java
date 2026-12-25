package com.hung.wms.common.util;

import java.util.Locale;

public final class LotNumbers {
    private LotNumbers() {
    }

    // " lot001 " and "LOT001" are the same label on the box
    public static String normalize(String lotNumber) {
        return lotNumber == null ? null : lotNumber.strip().toUpperCase(Locale.ROOT);
    }
}
