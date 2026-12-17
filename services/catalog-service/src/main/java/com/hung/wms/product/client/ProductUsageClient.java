package com.hung.wms.product.client;

import com.hung.wms.common.client.ServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ProductUsageClient {
    public enum Usage { UNUSED, STOCK, PENDING_ORDER, ORDER_IN_PROGRESS }

    private final ServiceClient monolith;
    private final ServiceClient inventory;

    public ProductUsageClient(@Value("${wms.services.monolith-url}") String url,
                              @Value("${wms.services.inventory-url}") String inventoryUrl) {
        inventory = new ServiceClient("Inventory service", inventoryUrl);
        monolith = new ServiceClient("Product usage service", url);
    }

    public Usage usage(String productId) {
        // Check open orders first. Once an order is RECEIVED, Inventory has already committed stock.
        Usage orders = monolith.call(client -> client.get().uri("/internal/products/{id}/usage", productId)
                .retrieve().body(Usage.class));
        if (orders != Usage.UNUSED) return orders;
        boolean stocked = inventory.call(client -> client.get().uri("/internal/products/{id}/in-stock", productId)
                .retrieve().body(Boolean.class));
        return stocked ? Usage.STOCK : Usage.UNUSED;
    }
}
