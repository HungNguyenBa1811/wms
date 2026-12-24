package com.hung.wms.product.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.CatalogClientProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;

@Component
public class ProductUsageClient {
    public enum Usage { UNUSED, STOCK, PENDING_ORDER, ORDER_IN_PROGRESS }

    private final ServiceClient purchasing;
    private final ServiceClient inventory;

    public ProductUsageClient(CatalogClientProperties properties, LoadBalancerClient loadBalancer) {
        inventory = new ServiceClient("Inventory service", properties.inventoryUrl(), loadBalancer);
        purchasing = new ServiceClient("Purchasing service", properties.purchasingUrl(), loadBalancer);
    }

    public Usage usage(String productId) {
        // Orders first: once an order is RECEIVED, its stock is already committed in Inventory
        Usage orders = purchasing.call(client -> client.get().uri("/internal/products/{id}/usage", productId)
                .retrieve().body(Usage.class));
        if (orders != Usage.UNUSED) return orders;
        boolean stocked = inventory.call(client -> client.get().uri("/internal/products/{id}/in-stock", productId)
                .retrieve().body(Boolean.class));
        return stocked ? Usage.STOCK : Usage.UNUSED;
    }
}
