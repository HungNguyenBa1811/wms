package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.dto.request.ReceivePurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.common.security.AuthenticatedUser;
import org.springframework.data.domain.Pageable;

public interface PurchaseOrderService {
    PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request);
    PurchaseOrderResponse addPurchaseOrderItem(String id, PurchaseOrderItemRequest request);
    PurchaseOrderResponse receivePurchaseOrder(String id, ReceivePurchaseOrderRequest request, AuthenticatedUser user);
    PurchaseOrderResponse retryReceipt(String id, AuthenticatedUser user);
    PageResponse<PurchaseOrderResponse> findAllPurchaseOrders(PurchaseOrderSearchRequest request, Pageable pageable);
    PurchaseOrderResponse findPurchaseOrderById(String id);
}
