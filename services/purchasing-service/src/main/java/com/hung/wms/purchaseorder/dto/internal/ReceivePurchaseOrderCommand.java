package com.hung.wms.purchaseorder.dto.internal;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import java.util.List;

public record ReceivePurchaseOrderCommand(String orderId, List<ReceiveItemRequest> items, AuthenticatedUser receiver) {
    public ReceivePurchaseOrderCommand {
        items = List.copyOf(items);
    }
}
