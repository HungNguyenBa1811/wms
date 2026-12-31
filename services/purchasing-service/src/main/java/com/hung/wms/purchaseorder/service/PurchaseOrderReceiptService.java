package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.dto.internal.ReceiptRejected;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;

/** Receiving an order: what users ask for, then what Inventory answers. */
public interface PurchaseOrderReceiptService {
    PurchaseOrderResponse receive(ReceivePurchaseOrderCommand command);
    PurchaseOrderResponse retry(String orderId, AuthenticatedUser user);
    PurchaseOrderResponse reconcile(String orderId);

    void confirm(InboundReceipt posted);
    void reject(ReceiptRejected rejection);
    void markUndelivered(InboundReceipt receipt);
}
