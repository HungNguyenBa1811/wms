package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.service.CreateRequestService;
import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.service.OrderReferenceService;
import org.springframework.transaction.support.TransactionTemplate;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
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

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
            throw new InvalidStateException("order.addItemNotPending", purchaseOrder.statusData());
        if (purchaseOrder.getPurchaseOrderItems().stream()
                .anyMatch(item -> item.getProductId().equals(request.getProductId())))
            throw new BadRequestException("order.productExists");
        addItems(purchaseOrder, List.of(request));
        return purchaseOrderMapper.toResponse(purchaseOrderRepository.save(purchaseOrder));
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
}
