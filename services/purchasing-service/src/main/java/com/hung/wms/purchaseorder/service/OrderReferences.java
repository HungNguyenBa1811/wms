package com.hung.wms.purchaseorder.service;

import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Single Purchasing instance. Register before asking Catalog or Inventory for its shared lock. A delete holding the
 * exclusive lock either sees an in-flight reference here, sees a committed PO, or finishes before
 * validation (which then omits the deleted id). Never wait for the PO from the delete callback.
 */
@Service
@RequiredArgsConstructor
public class OrderReferences {
    private final CatalogClient catalog;
    private final InventoryClient inventory;
    private final ConcurrentHashMap<String, Integer> inFlight = new ConcurrentHashMap<>();

    @Transactional(propagation = Propagation.MANDATORY)
    public Set<String> activeIds(Set<String> ids) {
        if (ids.isEmpty()) return Set.of();
        register(ids);
        return catalog.activeIds(ids);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public boolean activeWarehouse(String id) {
        register(Set.of("warehouse:" + id));
        return inventory.activeWarehouse(id);
    }

    public boolean warehouseInProgress(String id) {
        return inProgress("warehouse:" + id);
    }

    private void register(Set<String> ids) {
        ids.forEach(id -> inFlight.merge(id, 1, Integer::sum));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                ids.forEach(id -> inFlight.compute(id, (key, count) -> count == 1 ? null : count - 1));
            }
        });
    }

    public boolean inProgress(String id) {
        return inFlight.containsKey(id);
    }
}
