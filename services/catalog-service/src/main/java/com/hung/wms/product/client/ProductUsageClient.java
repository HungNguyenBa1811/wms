package com.hung.wms.product.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.CatalogClientProperties;
import org.springframework.stereotype.Component;

@Component
public class ProductUsageClient {
    public enum Usage { UNUSED, STOCK, PENDING_ORDER, ORDER_IN_PROGRESS }

    private final ServiceClient purchasing;
    private final ServiceClient inventory;

    public ProductUsageClient(CatalogClientProperties properties) {
        inventory = new ServiceClient("Inventory service", properties.inventoryUrl());
        purchasing = new ServiceClient("Purchasing service", properties.purchasingUrl());
    }

    public Usage usage(String productId) {
        // Check open orders first. Once an order is RECEIVED, Inventory has already committed stock.
        Usage orders = purchasing.call(client -> client.get().uri("/internal/products/{id}/usage", productId)
                .retrieve().body(Usage.class));
        if (orders != Usage.UNUSED) return orders;
        boolean stocked = inventory.call(client -> client.get().uri("/internal/products/{id}/in-stock", productId)
                .retrieve().body(Boolean.class));
        return stocked ? Usage.STOCK : Usage.UNUSED;
    }
}
