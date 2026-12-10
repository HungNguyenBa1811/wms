package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.inventory.service.LotReceipt;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.product.service.ProductLookupService;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import com.hung.wms.purchaseorder.dto.request.ReceivePurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.purchaseorder.repository.specification.PurchaseOrderSpecification;
import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import com.hung.wms.stockmovement.service.StockMovementService;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.service.SupplierLookupService;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.user.service.UserService;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
    private WarehouseLookupService warehouseLookupService;

    @Autowired
    private ProductLookupService productLookupService;

    @Autowired
    private UserService userService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private StockMovementService stockMovementService;

    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;

    @Override
    @Transactional
    public PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request) {
        PurchaseOrderEntity purchaseOrder = purchaseOrderMapper.toEntity(request);
        // FOR SHARE until commit: a delete of this supplier / warehouse (FOR UPDATE) running at the same time
        // either waits for this PO and then sees it as PENDING (409), or finishes first and this lookup gets 404
        SupplierEntity supplier = supplierLookupService
                .findActiveByIdForShare(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Supplier not found with id: " + request.getSupplierId()));
        WarehouseEntity warehouse = warehouseLookupService
                .findActiveByIdForShare(request.getWarehouseId())
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with id: " + request.getWarehouseId()));
        purchaseOrder.setSupplier(supplier);
        purchaseOrder.setWarehouse(warehouse);
        purchaseOrder.setStatus(PurchaseOrderStatus.PENDING);
        Map<String, ProductEntity> products = lockProducts(request.getItems());
        for (PurchaseOrderItemRequest itemRequest : request.getItems()) {
            addItem(purchaseOrder, itemRequest, () -> Optional.ofNullable(products.get(itemRequest.getProductId())));
        }
        return purchaseOrderMapper.toResponse(purchaseOrderRepository.save(purchaseOrder));
    }

    @Override
    @Transactional
    public PurchaseOrderResponse addPurchaseOrderItem(String id, PurchaseOrderItemRequest request) {
        PurchaseOrderEntity purchaseOrder = purchaseOrderRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found with id: " + id));
        if (purchaseOrder.getStatus() != PurchaseOrderStatus.PENDING)
            throw new InvalidStateException("Cannot add item: purchase order is not PENDING", statusData(purchaseOrder));
        // Business check (needs the items already saved in the PO). A duplicate inside one create request is
        // pure input and is rejected earlier by @UniqueProductIds on PurchaseOrderRequest
        if (purchaseOrder.getPurchaseOrderItems().stream()
                .anyMatch(item -> item.getProduct().getId().equals(request.getProductId())))
            throw new BadRequestException("Product already exists in this purchase order");
        addItem(purchaseOrder, request,
                () -> productLookupService.findActiveByIdForUpdate(request.getProductId()));
        return purchaseOrderMapper.toResponse(purchaseOrderRepository.save(purchaseOrder));
    }

    @Override
    @Transactional
    public PurchaseOrderResponse receivePurchaseOrder(String id, ReceivePurchaseOrderRequest request, Principal principal) {
        PurchaseOrderEntity purchaseOrder = purchaseOrderRepository
                .findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found with id: " + id));
        if (purchaseOrder.getStatus() != PurchaseOrderStatus.PENDING)
            throw new InvalidStateException("Cannot receive: purchase order is not PENDING", statusData(purchaseOrder));
        if (purchaseOrder.getPurchaseOrderItems().isEmpty())
            throw new BadRequestException("Cannot receive purchase order without items");
        List<LotReceipt> receipts = lotReceipts(purchaseOrder.getPurchaseOrderItems(), request.getItems());
        String currentUsername = principal.getName();
        UserEntity receivedBy = userService
                .findByUsername(currentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + currentUsername));
        WarehouseEntity warehouse = purchaseOrder.getWarehouse();
        // Adds to the inventory totals and to the lots in upsert statements (atomic in MySQL, see InventoryServiceImpl),
        // 409 if a lot number already in stock has another expiry date
        Map<String, InventoryLotEntity> lots = inventoryService.receive(warehouse.getId(), receipts);
        // No SELECT inside this loop: the stock movement INSERTs wait until commit and are sent as 1 JDBC batch
        for (PurchaseOrderItemEntity item : purchaseOrder.getPurchaseOrderItems()) {
            stockMovementService.recordInboundMovement(
                    item.getProduct(), warehouse, lots.get(item.getProduct().getId()), receivedBy, item.getQuantity(),
                    "Receive purchase order " + purchaseOrder.getId());
        }

        purchaseOrder.setStatus(PurchaseOrderStatus.RECEIVED);
        purchaseOrder.setReceivedAt(LocalDateTime.now());
        purchaseOrder.setReceivedBy(receivedBy);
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
                .orElseThrow(() -> new ResourceNotFoundException("Purchase order not found with id: " + id));
        return purchaseOrderMapper.toResponse(purchaseOrder);
    }

    // productLookup runs after the callers' duplicate check, so in add item a duplicate fails with 400 before
    // the product row is locked / looked up (404)
    private void addItem(PurchaseOrderEntity purchaseOrder, PurchaseOrderItemRequest request,
                         Supplier<Optional<ProductEntity>> productLookup) {
        PurchaseOrderItemEntity item = purchaseOrderMapper.toItemEntity(request);
        ProductEntity product = productLookup.get()
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + request.getProductId()));
        item.setProduct(product);
        item.setPurchaseOrder(purchaseOrder);
        purchaseOrder.getPurchaseOrderItems().add(item);
    }

    // 1 SELECT ... FOR UPDATE for all products of the request. A missing / soft-deleted product is simply
    // absent from the map, addItem then throws the same 404 as before.
    private Map<String, ProductEntity> lockProducts(List<PurchaseOrderItemRequest> items) {
        Set<String> productIds = items.stream()
                .map(PurchaseOrderItemRequest::getProductId)
                .collect(Collectors.toSet());
        if (productIds.isEmpty()) return Map.of();
        return productLookupService.findAllActiveByIdInForUpdate(productIds).stream()
                .collect(Collectors.toMap(ProductEntity::getId, Function.identity()));
    }

    // One receipt per PO item: the lot / expiry date from the request, the quantity from the PO item. The request
    // must name exactly the products of the PO (duplicates are rejected earlier by @UniqueProductIds)
    private List<LotReceipt> lotReceipts(List<PurchaseOrderItemEntity> items, List<ReceiveItemRequest> lines) {
        Map<String, ReceiveItemRequest> lineByProduct = lines.stream()
                .collect(Collectors.toMap(ReceiveItemRequest::getProductId, Function.identity()));
        Set<String> productIdsInOrder = items.stream()
                .map(item -> item.getProduct().getId())
                .collect(Collectors.toSet());
        for (String productId : lineByProduct.keySet()) {
            if (!productIdsInOrder.contains(productId))
                throw new BadRequestException("Product " + productId + " is not in this purchase order");
        }
        List<LotReceipt> receipts = new ArrayList<>();
        for (PurchaseOrderItemEntity item : items) {
            String productId = item.getProduct().getId();
            ReceiveItemRequest line = lineByProduct.get(productId);
            if (line == null)
                throw new BadRequestException("Missing lot for product " + productId);
            receipts.add(new LotReceipt(productId, line.getLotNumber(), line.getExpiryDate(), item.getQuantity()));
        }
        return receipts;
    }

    // ErrorResponse.data of the 409: the client reads the current status instead of parsing the message
    private Map<String, Object> statusData(PurchaseOrderEntity purchaseOrder) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("purchaseOrderId", purchaseOrder.getId());
        data.put("status", purchaseOrder.getStatus());
        return data;
    }
}
