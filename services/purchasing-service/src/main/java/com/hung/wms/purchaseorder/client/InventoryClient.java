package com.hung.wms.purchaseorder.client;

import com.hung.wms.common.client.ServiceClient;
import com.hung.wms.common.config.PurchasingClientProperties;
import com.hung.wms.common.config.ReceiptProperties;
import com.hung.wms.common.dto.response.ErrorResponse;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.LotExpiryMismatchException;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import java.util.Map;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;

@Component
public class InventoryClient {
    private final ServiceClient inventory;
    private final String receiptKey;

    public InventoryClient(PurchasingClientProperties properties, ReceiptProperties receiptProperties,
                           LoadBalancerClient loadBalancer) {
        inventory = new ServiceClient("Inventory", properties.inventoryUrl(), loadBalancer);
        this.receiptKey = receiptProperties.receiptKey();
    }

    public boolean activeWarehouse(String id) {
        return inventory.call(client -> client.get().uri("/internal/warehouses/{id}/active", id)
                .retrieve().body(Boolean.class));
    }

    public boolean receiptPosted(InboundReceipt receipt) {
        return inventory.call(client -> {
            try {
                return client.post().uri("/internal/receipts/posted")
                        .body(receipt).retrieve().body(Boolean.class);
            } catch (HttpClientErrorException.Conflict conflict) {
                throw new InvalidStateException("receipt.differentPosted");
            }
        });
    }

    public void receive(InboundReceipt receipt) {
        String acknowledged = inventory.call(client -> {
            try {
                return client.post().uri("/internal/receipts").header("X-WMS-Receipt-Key", receiptKey)
                        .body(receipt).retrieve().body(String.class);
            } catch (HttpClientErrorException.Conflict conflict) {
                ErrorResponse error = conflict.getResponseBodyAs(ErrorResponse.class);
                // Only a rejected lot guarantees that no stock was written
                if (error != null && LotExpiryMismatchException.CODE.equals(error.getCode())) {
                    Map<?, ?> data = error.getData() instanceof Map<?, ?> map ? map : Map.of();
                    throw new LotExpiryMismatchException(data.get("lotNumber"), data.get("productId"), error.getData());
                }
                throw conflict;
            }
        });
        if (!receipt.orderId().equals(acknowledged))
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "receipt.invalidAcknowledgement");
    }
}
