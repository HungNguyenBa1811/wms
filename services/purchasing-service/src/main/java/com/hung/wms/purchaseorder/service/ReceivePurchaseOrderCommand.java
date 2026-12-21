package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import java.util.List;

// Constructed after request validation. The receiver comes from the authenticated principal.
public record ReceivePurchaseOrderCommand(String orderId, List<ReceiveItemRequest> items, AuthenticatedUser receiver) {
    public ReceivePurchaseOrderCommand {
        items = List.copyOf(items);
    }
}
