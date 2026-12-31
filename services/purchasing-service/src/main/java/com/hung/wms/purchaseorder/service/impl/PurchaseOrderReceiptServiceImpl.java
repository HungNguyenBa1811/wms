package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.common.config.ReceiptProperties;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.messaging.service.OutboxService;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.common.util.LotNumbers;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt;
import com.hung.wms.purchaseorder.dto.internal.InboundReceipt.LotReceipt;
import com.hung.wms.purchaseorder.dto.internal.ReceiptError;
import com.hung.wms.purchaseorder.dto.internal.ReceiptRejected;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.purchaseorder.service.PurchaseOrderReceiptService;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Slf4j
@Service
public class PurchaseOrderReceiptServiceImpl implements PurchaseOrderReceiptService {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired
    private PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;

    @Autowired
    private OutboxService outbox;

    @Autowired
    private InventoryClient inventory;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private ReceiptProperties properties;

    @Override
    @Transactional
    public PurchaseOrderResponse receive(ReceivePurchaseOrderCommand command) {
        PurchaseOrderEntity order = lockedOrder(command.orderId());
        if (order.getStatus() == PurchaseOrderStatus.RECEIVED)
            throw new InvalidStateException("order.receiveNotPending", order.statusData());
        if (order.getPurchaseOrderItems().isEmpty())
            throw new BadRequestException("order.receiveWithoutItems");

        InboundReceipt receipt = receiptOf(order, command);
        if (order.getStatus() == PurchaseOrderStatus.RECEIVING) {
            // The same request again: the first one is already on its way
            if (!receipt.equals(pendingReceipt(order, command.receiver())))
                throw new InvalidStateException("receipt.unconfirmed", order.statusData());
            return purchaseOrderMapper.toResponse(order);
        }
        order.setPendingReceipt(JSON.writeValueAsString(receipt));
        order.setStatus(PurchaseOrderStatus.RECEIVING);
        request(order, receipt);
        return purchaseOrderMapper.toResponse(order);
    }

    @Override
    @Transactional
    public PurchaseOrderResponse retry(String orderId, AuthenticatedUser user) {
        PurchaseOrderEntity order = overdueOrder(orderId);
        request(order, pendingReceipt(order, user));
        return purchaseOrderMapper.toResponse(order);
    }

    // Inventory is asked outside a transaction, so the order is not locked during the call
    @Override
    public PurchaseOrderResponse reconcile(String orderId) {
        InboundReceipt pending = transaction.execute(tx -> pendingReceipt(overdueOrder(orderId)));
        Optional<InboundReceipt> posted = inventory.findReceipt(orderId);
        return transaction.execute(tx -> {
            PurchaseOrderEntity order = lockedOrder(orderId);
            if (posted.isPresent()) {
                settle(order, posted.get());
                if (order.getStatus() != PurchaseOrderStatus.RECEIVED)
                    throw new InvalidStateException("receipt.differentPosted", order.statusData());
            } else {
                // Checked again: the receiver may have sent it meanwhile
                if (!pending.equals(pendingReceipt(overdueOrder(orderId))))
                    throw new InvalidStateException("receipt.changed", order.statusData());
                reopen(order);
            }
            return purchaseOrderMapper.toResponse(order);
        });
    }

    @Override
    @Transactional
    public void confirm(InboundReceipt posted) {
        settle(lockedOrder(posted.orderId()), posted);
    }

    @Override
    @Transactional
    public void reject(ReceiptRejected rejection) {
        PurchaseOrderEntity order = lockedOrder(rejection.receipt().orderId());
        if (!isWaitingFor(order, rejection.receipt())) return;
        order.setLastError(new ReceiptError(rejection.reason(), rejection.args()).toJson());
        reopen(order);
    }

    @Override
    @Transactional
    public void markUndelivered(InboundReceipt receipt) {
        PurchaseOrderEntity order = lockedOrder(receipt.orderId());
        if (!isWaitingFor(order, receipt)) return;
        log.error("Purchase order {} needs a manual check: Inventory gave up on its receipt", order.getId());
        order.setLastError(ReceiptError.of("receipt.unexpectedError").toJson());
        order.setReceiptDueAt(null);
    }

    private void request(PurchaseOrderEntity order, InboundReceipt receipt) {
        order.setReceiptDueAt(LocalDateTime.now().plus(properties.answerTimeout()));
        order.setLastError(null);
        outbox.add("receipt.requested", receipt);
    }

    // The stock has changed, so the order follows it, even if it was reopened or sent again with other lots meanwhile
    private void settle(PurchaseOrderEntity order, InboundReceipt posted) {
        if (order.getStatus() == PurchaseOrderStatus.RECEIVED) return;
        if (!hasItemsOf(order, posted)) {
            log.error("Purchase order {} needs a manual check: Inventory posted other quantities", order.getId());
            order.setLastError(ReceiptError.of("receipt.differentPosted").toJson());
            order.setReceiptDueAt(null);
            return;
        }
        boolean otherLots = order.getStatus() == PurchaseOrderStatus.RECEIVING && !posted.equals(pendingReceipt(order));
        order.setLastError(otherLots ? ReceiptError.of("receipt.earlierPosted").toJson() : null);
        order.setStatus(PurchaseOrderStatus.RECEIVED);
        order.setPendingReceipt(null);
        order.setReceiptDueAt(null);
        order.setReceivedAt(LocalDateTime.now());
        order.setReceivedById(posted.userId());
        order.setReceivedByUsername(posted.username());
    }

    private static boolean hasItemsOf(PurchaseOrderEntity order, InboundReceipt receipt) {
        Map<String, Integer> ordered = order.getPurchaseOrderItems().stream()
                .collect(Collectors.toMap(PurchaseOrderItemEntity::getProductId, PurchaseOrderItemEntity::getQuantity));
        Map<String, Integer> posted = receipt.items().stream()
                .collect(Collectors.toMap(LotReceipt::productId, LotReceipt::quantity));
        return ordered.equals(posted);
    }

    // An answer about a receipt that was replaced or settled no longer matters
    private boolean isWaitingFor(PurchaseOrderEntity order, InboundReceipt receipt) {
        return order.getStatus() == PurchaseOrderStatus.RECEIVING && receipt.equals(pendingReceipt(order));
    }

    private void reopen(PurchaseOrderEntity order) {
        order.setPendingReceipt(null);
        order.setReceiptDueAt(null);
        order.setStatus(PurchaseOrderStatus.PENDING);
    }

    private PurchaseOrderEntity lockedOrder(String id) {
        return purchaseOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("order.notFound", id));
    }

    private PurchaseOrderEntity overdueOrder(String id) {
        PurchaseOrderEntity order = lockedOrder(id);
        if (order.getStatus() != PurchaseOrderStatus.RECEIVING)
            throw new InvalidStateException("receipt.notAwaiting", order.statusData());
        if (!order.isReceiptOverdue())
            throw new InvalidStateException("receipt.stillSending", order.statusData());
        return order;
    }

    private InboundReceipt pendingReceipt(PurchaseOrderEntity order) {
        return JSON.readValue(order.getPendingReceipt(), InboundReceipt.class);
    }

    private InboundReceipt pendingReceipt(PurchaseOrderEntity order, AuthenticatedUser user) {
        InboundReceipt receipt = pendingReceipt(order);
        if (!receipt.userId().equals(user.id()))
            throw new InvalidStateException("receipt.otherReceiver", order.statusData());
        return receipt;
    }

    private static InboundReceipt receiptOf(PurchaseOrderEntity order, ReceivePurchaseOrderCommand command) {
        List<LotReceipt> lots = lotReceipts(order.getPurchaseOrderItems(), command.items());
        lots.sort(Comparator.comparing(LotReceipt::productId));
        return InboundReceipt.builder()
                .orderId(order.getId())
                .warehouseId(order.getWarehouseId())
                .userId(command.receiver().id())
                .username(command.receiver().username())
                .items(lots)
                .build();
    }

    private static List<LotReceipt> lotReceipts(List<PurchaseOrderItemEntity> items, List<ReceiveItemRequest> lines) {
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
}
