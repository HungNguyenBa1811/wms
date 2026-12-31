package com.hung.wms.product.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.CatalogClientProperties;
import com.hung.wms.product.enums.ProductUsage;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;

@Component
public class ProductUsageClient {
    private final ServiceClient purchasing;
    private final ServiceClient inventory;

    public ProductUsageClient(CatalogClientProperties properties, LoadBalancerClient loadBalancer) {
        inventory = new ServiceClient("Inventory", properties.inventoryUrl(), loadBalancer);
        purchasing = new ServiceClient("Purchasing", properties.purchasingUrl(), loadBalancer);
    }

    public ProductUsage usage(String productId) {
        // Orders first: once an order is RECEIVED, its stock is already committed in Inventory
        ProductUsage orders = purchasing.call(client -> client.get().uri("/internal/products/{id}/usage", productId)
                .retrieve().body(ProductUsage.class));
        if (orders != ProductUsage.UNUSED) return orders;
        boolean stocked = inventory.call(client -> client.get().uri("/internal/products/{id}/in-stock", productId)
                .retrieve().body(Boolean.class));
        return stocked ? ProductUsage.STOCK : ProductUsage.UNUSED;
    }
}
