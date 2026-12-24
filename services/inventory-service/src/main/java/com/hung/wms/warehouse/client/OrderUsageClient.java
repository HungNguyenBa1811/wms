package com.hung.wms.warehouse.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.InventoryClientProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;

@Component
public class OrderUsageClient {
    private final ServiceClient orders;

    public OrderUsageClient(InventoryClientProperties properties, LoadBalancerClient loadBalancer) {
        orders = new ServiceClient("Purchasing service", properties.purchasingUrl(), loadBalancer);
    }

    public boolean hasPendingOrdersForWarehouse(String id) {
        return orders.call(client -> client.get().uri("/internal/warehouses/{id}/in-use", id)
                .retrieve().body(Boolean.class));
    }
}
