package com.hung.wms.warehouse.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.InventoryClientProperties;
import org.springframework.stereotype.Component;

@Component
public class OrderUsageClient {
    private final ServiceClient orders;

    public OrderUsageClient(InventoryClientProperties properties) {
        orders = new ServiceClient("Purchasing service", properties.purchasingUrl());
    }

    public boolean hasPendingOrdersForWarehouse(String id) {
        return orders.call(client -> client.get().uri("/internal/warehouses/{id}/in-use", id)
                .retrieve().body(Boolean.class));
    }
}
