package com.hung.wms.purchaseorder.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.PurchasingClientProperties;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import java.util.Optional;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
public class InventoryClient {
    private final ServiceClient inventory;

    public InventoryClient(PurchasingClientProperties properties, LoadBalancerClient loadBalancer) {
        inventory = new ServiceClient("Inventory", properties.inventoryUrl(), loadBalancer);
    }

    public boolean activeWarehouse(String id) {
        return inventory.call(client -> client.get().uri("/internal/warehouses/{id}/active", id)
                .retrieve().body(Boolean.class));
    }

    /** The receipt that Inventory posted for this order, if any. */
    public Optional<InboundReceipt> findReceipt(String orderId) {
        return inventory.call(client -> {
            try {
                return Optional.ofNullable(client.get().uri("/internal/receipts/{orderId}", orderId)
                        .retrieve().body(InboundReceipt.class));
            } catch (HttpClientErrorException.NotFound notPosted) {
                return Optional.empty();
            }
        });
    }
}
