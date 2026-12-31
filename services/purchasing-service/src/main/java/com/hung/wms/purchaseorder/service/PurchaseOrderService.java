package com.hung.wms.purchaseorder.service;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import java.util.UUID;
import org.springframework.data.domain.Pageable;

public interface PurchaseOrderService {
    PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request, UUID requestKey);
    PurchaseOrderResponse addPurchaseOrderItem(String id, PurchaseOrderItemRequest request);
    PageResponse<PurchaseOrderResponse> findAllPurchaseOrders(PurchaseOrderSearchRequest request, Pageable pageable);
    PurchaseOrderResponse findPurchaseOrderById(String id);
}
