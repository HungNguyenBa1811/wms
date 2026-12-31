package com.hung.wms.purchaseorder.service;

import java.util.Set;
import java.util.function.Supplier;

public interface OrderReferenceService {
    static String product(String id) {
        return "product:" + id;
    }

    static String warehouse(String id) {
        return "warehouse:" + id;
    }

    <T> T hold(Set<String> references, Supplier<T> work);

    boolean inProgress(String reference);

    void deleteExpired();
}
