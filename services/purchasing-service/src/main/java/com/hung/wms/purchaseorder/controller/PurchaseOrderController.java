package com.hung.wms.purchaseorder.controller;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.dto.request.ReceivePurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.service.PurchaseOrderReceiptService;
import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {
    @Autowired
    private PurchaseOrderService purchaseOrderService;

    @Autowired
    private PurchaseOrderReceiptService receiptService;

    @GetMapping
    public ResponseEntity<PageResponse<PurchaseOrderResponse>> getPurchaseOrder(
            @Valid PurchaseOrderSearchRequest purchaseOrderSearchRequest,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PageResponse<PurchaseOrderResponse> result = purchaseOrderService.findAllPurchaseOrders(purchaseOrderSearchRequest, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseOrderResponse> getPurchaseOrderById(@PathVariable String id) {
        PurchaseOrderResponse result = purchaseOrderService.findPurchaseOrderById(id);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @PostMapping
    public ResponseEntity<PurchaseOrderResponse> createPurchaseOrder(
            @Valid @RequestBody PurchaseOrderRequest purchaseOrderRequest,
            @RequestHeader(name = "Idempotency-Key", required = false) UUID requestKey) {
        PurchaseOrderResponse result = purchaseOrderService.createPurchaseOrder(purchaseOrderRequest, requestKey);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @PostMapping("/{id}/items")
    public ResponseEntity<PurchaseOrderResponse> addPurchaseOrderItem(@PathVariable String id,
                                                                      @Valid @RequestBody PurchaseOrderItemRequest purchaseOrderItemRequest) {
        PurchaseOrderResponse result = purchaseOrderService.addPurchaseOrderItem(id, purchaseOrderItemRequest);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @PostMapping("/{id}/receive")
    public ResponseEntity<PurchaseOrderResponse> receivePurchaseOrder(@PathVariable String id,
                                                                      @Valid @RequestBody ReceivePurchaseOrderRequest request,
                                                                      @AuthenticationPrincipal AuthenticatedUser user) {
        PurchaseOrderResponse result = receiptService.receive(
                new ReceivePurchaseOrderCommand(id, request.getItems(), user));
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(result);
    }

    @PostMapping("/{id}/receive/retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PurchaseOrderResponse retryReceipt(@PathVariable String id, @AuthenticationPrincipal AuthenticatedUser user) {
        return receiptService.retry(id, user);
    }

    @PostMapping("/{id}/receive/reconcile")
    public PurchaseOrderResponse reconcileReceipt(@PathVariable String id) {
        return receiptService.reconcile(id);
    }
}
