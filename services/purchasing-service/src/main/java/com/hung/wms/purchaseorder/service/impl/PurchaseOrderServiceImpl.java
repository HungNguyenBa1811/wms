package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.common.config.ReceiptRetryProperties;
import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.LotExpiryMismatchException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.common.service.CreateRequestService;
import com.hung.wms.common.util.LotNumbers;
import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt.LotReceipt;
import com.hung.wms.purchaseorder.dto.internal.ReceiptError;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.service.OrderReferenceService;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.purchaseorder.repository.specification.PurchaseOrderSpecification;
import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.service.SupplierLookupService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class PurchaseOrderServiceImpl implements PurchaseOrderService {
    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    private SupplierLookupService supplierLookupService;

    @Autowired
    private OrderReferenceService orderReferenceService;

    @Autowired
    private CatalogClient catalog;

    @Autowired
    private InventoryClient inventory;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private CreateRequestService createRequestService;

    @Autowired
    private ReceiptRetryProperties retry;

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Limit RETRY_BATCH = Limit.of(100);

    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;

    @Override
    public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request, UUID requestKey) {
        Set<String> references = request.getItems().stream()
                .map(item -> OrderReferenceService.product(item.getProductId()))
                .collect(Collectors.toSet());
        references.add(OrderReferenceService.warehouse(request.getWarehouseId()));
        return orderReferenceService.hold(references, () -> transaction.execute(tx -> createRequestService.run(requestKey, request,
                () -> create(request), PurchaseOrderResponse::getId, this::findPurchaseOrderById)));
    }

    private PurchaseOrderResponse create(PurchaseOrderRequest request) {
        PurchaseOrderEntity purchaseOrder = purchaseOrderMapper.toEntity(request);
        SupplierEntity supplier = supplierLookupService
                .findActiveByIdForShare(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("supplier.notFound", request.getSupplierId()));
        if (!inventory.activeWarehouse(request.getWarehouseId()))
            throw new ResourceNotFoundException("warehouse.notFound", request.getWarehouseId());
        purchaseOrder.setSupplier(supplier);
        purchaseOrder.setWarehouseId(request.getWarehouseId());
        purchaseOrder.setStatus(PurchaseOrderStatus.PENDING);
        addItems(purchaseOrder, request.getItems());
        return purchaseOrderMapper.toResponse(purchaseOrderRepository.save(purchaseOrder));
    }

    @Override
    public PurchaseOrderResponse addPurchaseOrderItem(String id, PurchaseOrderItemRequest request) {
        return orderReferenceService.hold(Set.of(OrderReferenceService.product(request.getProductId())),
                () -> transaction.execute(tx -> addItem(id, request)));
    }

    private PurchaseOrderResponse addItem(String id, PurchaseOrderItemRequest request) {
        PurchaseOrderEntity purchaseOrder = purchaseOrderRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("order.notFound", id));
        if (purchaseOrder.getStatus() != PurchaseOrderStatus.PENDING)
            throw new InvalidStateException("order.addItemNotPending", statusData(purchaseOrder));
        if (purchaseOrder.getPurchaseOrderItems().stream()
                .anyMatch(item -> item.getProductId().equals(request.getProductId())))
            throw new BadRequestException("order.productExists");
        addItems(purchaseOrder, List.of(request));
        return purchaseOrderMapper.toResponse(purchaseOrderRepository.save(purchaseOrder));
    }

    @Override
    public PurchaseOrderResponse receivePurchaseOrder(ReceivePurchaseOrderCommand command) {
        InboundReceipt receipt = transaction.execute(tx -> prepare(command));
        return deliver(receipt);
    }

    @Override
    public PurchaseOrderResponse retryReceipt(String id, AuthenticatedUser user) {
        InboundReceipt receipt = transaction.execute(tx -> {
            PurchaseOrderEntity order = lockedOrder(id);
            InboundReceipt pending = pendingReceipt(order, user);
            postponeRetry(order);
            return pending;
        });
        return deliver(receipt);
    }

    @Override
    public void retryDueReceipts() {
        purchaseOrderRepository.findIdsToRetry(PurchaseOrderStatus.RECEIVING, LocalDateTime.now(), RETRY_BATCH)
                .forEach(this::retryDueReceipt);
    }

    private void retryDueReceipt(String id) {
        try {
            InboundReceipt receipt = transaction.execute(tx -> claimRetry(id));
            if (receipt != null) deliver(receipt);
        } catch (RuntimeException ex) {
            log.warn("Automatic receipt of purchase order {} failed", id, ex);
        }
    }

    // Count the attempt and plan the next one before calling Inventory: another instance then skips this order,
    // and a crash during the call still leaves it due later
    private InboundReceipt claimRetry(String id) {
        PurchaseOrderEntity order = lockedOrder(id);
        LocalDateTime now = LocalDateTime.now();
        if (order.getStatus() != PurchaseOrderStatus.RECEIVING
                || order.getNextRetryAt() == null || order.getNextRetryAt().isAfter(now))
            return null;
        if (order.getRetryCount() >= retry.maxAttempts()) {
            order.setNextRetryAt(null);
            log.error("Purchase order {} needs a manual check: {} automatic attempts failed", id, order.getRetryCount());
            return null;
        }
        int attempt = order.getRetryCount() + 1;
        order.setRetryCount(attempt);
        // After the last attempt wait once more before giving up: Inventory may still be posting it
        order.setNextRetryAt(now.plus(attempt < retry.maxAttempts()
                ? retry.firstDelay().multipliedBy(1L << attempt)
                : retry.firstDelay()));
        return pendingReceipt(order);
    }

    // A user is sending the receipt now: keep the job and reconcileReceipt away until the answer is known
    private void postponeRetry(PurchaseOrderEntity order) {
        LocalDateTime earliest = LocalDateTime.now().plus(retry.firstDelay());
        if (order.getNextRetryAt() == null || order.getNextRetryAt().isBefore(earliest))
            order.setNextRetryAt(earliest);
    }

    @Override
    public PurchaseOrderResponse reconcileReceipt(String id) {
        InboundReceipt receipt = transaction.execute(tx -> pendingReceipt(unansweredOrder(id)));
        if (inventory.receiptPosted(receipt)) return confirm(receipt);
        return transaction.execute(tx -> {
            // Checked again: the receiver may have sent it meanwhile
            PurchaseOrderEntity order = unansweredOrder(id);
            if (!receipt.equals(pendingReceipt(order)))
                throw new InvalidStateException("receipt.changed", statusData(order));
            reopen(order);
            return purchaseOrderMapper.toResponse(order);
        });
    }

    private PurchaseOrderEntity unansweredOrder(String id) {
        PurchaseOrderEntity order = lockedOrder(id);
        if (order.getStatus() != PurchaseOrderStatus.RECEIVING)
            throw new InvalidStateException("receipt.notAwaiting", statusData(order));
        if (order.getNextRetryAt() != null)
            throw new InvalidStateException("receipt.stillSending",
                    statusData(order));
        return order;
    }

    private void reopen(PurchaseOrderEntity order) {
        order.setPendingReceipt(null);
        order.setNextRetryAt(null);
        order.setStatus(PurchaseOrderStatus.PENDING);
    }

    private PurchaseOrderEntity lockedOrder(String id) {
        return purchaseOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("order.notFound", id));
    }

    private InboundReceipt pendingReceipt(PurchaseOrderEntity order) {
        if (order.getStatus() != PurchaseOrderStatus.RECEIVING)
            throw new InvalidStateException("receipt.notAwaiting", statusData(order));
        return JSON.readValue(order.getPendingReceipt(), InboundReceipt.class);
    }

    private InboundReceipt pendingReceipt(PurchaseOrderEntity order, AuthenticatedUser user) {
        InboundReceipt receipt = pendingReceipt(order);
        if (!receipt.userId().equals(user.id()))
            throw new InvalidStateException("receipt.otherReceiver", statusData(order));
        return receipt;
    }

    private InboundReceipt prepare(ReceivePurchaseOrderCommand command) {
        PurchaseOrderEntity order = lockedOrder(command.orderId());
        AuthenticatedUser user = command.receiver();
        if (order.getStatus() == PurchaseOrderStatus.RECEIVED)
            throw new InvalidStateException("order.receiveNotPending", statusData(order));
        if (order.getPurchaseOrderItems().isEmpty())
            throw new BadRequestException("order.receiveWithoutItems");

        List<LotReceipt> lines = lotReceipts(order.getPurchaseOrderItems(), command.items());
        lines.sort(java.util.Comparator.comparing(LotReceipt::productId));
        InboundReceipt receipt = InboundReceipt.builder()
                .orderId(order.getId())
                .warehouseId(order.getWarehouseId())
                .userId(user.id())
                .username(user.username())
                .items(lines)
                .build();
        if (order.getStatus() == PurchaseOrderStatus.RECEIVING) {
            if (!receipt.equals(pendingReceipt(order, user)))
                throw new InvalidStateException("receipt.unconfirmed", statusData(order));
            postponeRetry(order);
            return receipt;
        }
        order.setPendingReceipt(JSON.writeValueAsString(receipt));
        order.setStatus(PurchaseOrderStatus.RECEIVING);
        order.setRetryCount(0);
        order.setNextRetryAt(LocalDateTime.now().plus(retry.firstDelay()));
        order.setLastError(null);
        return receipt;
    }

    private PurchaseOrderResponse deliver(InboundReceipt receipt) {
        try {
            inventory.receive(receipt);
            return confirm(receipt);
        } catch (RuntimeException ex) {
            transaction.execute(tx -> {
                recordFailure(receipt, ex);
                return null;
            });
            throw ex;
        }
    }

    private void recordFailure(InboundReceipt receipt, RuntimeException failure) {
        PurchaseOrderEntity order = lockedOrder(receipt.orderId());
        // Someone else already settled this receipt
        if (order.getStatus() != PurchaseOrderStatus.RECEIVING || !receipt.equals(pendingReceipt(order))) return;
        order.setLastError(ReceiptError.of(failure).toJson());
        if (failure instanceof LotExpiryMismatchException) reopen(order);
    }

    private PurchaseOrderResponse confirm(InboundReceipt receipt) {
        return transaction.execute(tx -> {
            PurchaseOrderEntity order = lockedOrder(receipt.orderId());
            if (order.getStatus() != PurchaseOrderStatus.RECEIVING || !receipt.equals(pendingReceipt(order)))
                throw new InvalidStateException("order.receiveNotPending", statusData(order));
            order.setStatus(PurchaseOrderStatus.RECEIVED);
            order.setPendingReceipt(null);
            order.setNextRetryAt(null);
            order.setLastError(null);
            order.setReceivedAt(LocalDateTime.now());
            order.setReceivedById(receipt.userId());
            order.setReceivedByUsername(receipt.username());
            return purchaseOrderMapper.toResponse(purchaseOrderRepository.save(order));
        });
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderResponse> findAllPurchaseOrders(PurchaseOrderSearchRequest request, Pageable pageable) {
        Page<PurchaseOrderEntity> purchaseOrderEntityPage = purchaseOrderRepository
                .findAll(PurchaseOrderSpecification.search(request), pageable);
        return new PageResponse<>(purchaseOrderEntityPage.map(purchaseOrderMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PurchaseOrderResponse findPurchaseOrderById(String id) {
        PurchaseOrderEntity purchaseOrder = purchaseOrderRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("order.notFound", id));
        return purchaseOrderMapper.toResponse(purchaseOrder);
    }

    private void addItems(PurchaseOrderEntity order, List<PurchaseOrderItemRequest> requests) {
        if (requests.isEmpty()) return;
        Set<String> ids = requests.stream().map(PurchaseOrderItemRequest::getProductId).collect(Collectors.toSet());
        Set<String> active = catalog.activeIds(ids);
        List<PurchaseOrderItemEntity> items = order.getPurchaseOrderItems();
        int lineNumber = items.isEmpty() ? 0 : items.get(items.size() - 1).getLineNumber();
        for (PurchaseOrderItemRequest request : requests) {
            if (!active.contains(request.getProductId()))
                throw new ResourceNotFoundException("product.notFound", request.getProductId());
            PurchaseOrderItemEntity item = purchaseOrderMapper.toItemEntity(request);
            item.setPurchaseOrder(order);
            item.setLineNumber(++lineNumber);
            items.add(item);
        }
    }

    private List<LotReceipt> lotReceipts(List<PurchaseOrderItemEntity> items, List<ReceiveItemRequest> lines) {
        Map<String, ReceiveItemRequest> lineByProduct = lines.stream()
                .collect(Collectors.toMap(ReceiveItemRequest::getProductId, Function.identity()));
        Set<String> productIdsInOrder = items.stream()
                .map(PurchaseOrderItemEntity::getProductId)
                .collect(Collectors.toSet());
        for (String productId : lineByProduct.keySet()) {
            if (!productIdsInOrder.contains(productId))
                throw new BadRequestException("order.productNotInOrder", productId);
        }
        List<LotReceipt> receipts = new ArrayList<>();
        for (PurchaseOrderItemEntity item : items) {
            String productId = item.getProductId();
            ReceiveItemRequest line = lineByProduct.get(productId);
            if (line == null)
                throw new BadRequestException("order.missingLot", productId);
            receipts.add(LotReceipt.builder()
                    .productId(productId)
                    .lotNumber(LotNumbers.normalize(line.getLotNumber()))
                    .expiryDate(line.getExpiryDate())
                    .quantity(item.getQuantity())
                    .build());
        }
        return receipts;
    }

    private Map<String, Object> statusData(PurchaseOrderEntity purchaseOrder) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("purchaseOrderId", purchaseOrder.getId());
        data.put("status", purchaseOrder.getStatus());
        return data;
    }
}
