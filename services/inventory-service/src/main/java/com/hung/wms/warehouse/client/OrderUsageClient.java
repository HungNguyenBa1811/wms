package com.hung.wms.warehouse.client;

import com.hung.wms.common.client.ServiceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OrderUsageClient {
    private final ServiceClient orders;

    public OrderUsageClient(@Value("${wms.services.monolith-url}") String url) {
        orders = new ServiceClient("Purchase order service", url);
    }

    public boolean hasPendingOrdersForWarehouse(String id) {
        return orders.call(client -> client.get().uri("/internal/warehouses/{id}/in-use", id)
                .retrieve().body(Boolean.class));
    }
}
