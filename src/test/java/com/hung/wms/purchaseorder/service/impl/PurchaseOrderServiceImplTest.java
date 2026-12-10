package com.hung.wms.purchaseorder.service.impl;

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
import com.hung.wms.purchaseorder.dto.request.ReceiveItemRequest;
import com.hung.wms.purchaseorder.dto.request.ReceivePurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.stockmovement.service.StockMovementService;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.service.SupplierLookupService;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.user.service.UserService;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.Mock;
import org.mockito.quality.Strictness;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
// Mapper stubs are shared by every test; not every test reaches toItemEntity / toResponse
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("PurchaseOrderServiceImpl")
class PurchaseOrderServiceImplTest {
    private static final String PO_ID = "po-1";
    private static final String SUPPLIER_ID = "supplier-1";
    private static final String WAREHOUSE_ID = "warehouse-1";
    private static final String PRODUCT_A = "product-a";
    private static final String PRODUCT_B = "product-b";
    private static final String USERNAME = "admin";

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;
    @Mock
    private SupplierLookupService supplierLookupService;
    @Mock
    private WarehouseLookupService warehouseLookupService;
    @Mock
    private ProductLookupService productLookupService;
    @Mock
    private UserService userService;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private StockMovementService stockMovementService;
    @Mock
    private PurchaseOrderMapper purchaseOrderMapper;

    @InjectMocks
    private PurchaseOrderServiceImpl purchaseOrderService;

    private final PurchaseOrderResponse convertedResponse = new PurchaseOrderResponse();
    private final Principal principal = () -> USERNAME;

    @BeforeEach
    void stubMapper() {
        when(purchaseOrderMapper.toEntity(any(PurchaseOrderRequest.class)))
                .thenAnswer(invocation -> new PurchaseOrderEntity());
        when(purchaseOrderMapper.toItemEntity(any(PurchaseOrderItemRequest.class)))
                .thenAnswer(invocation -> {
                    PurchaseOrderItemRequest request = invocation.getArgument(0);
                    PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
                    item.setQuantity(request.getQuantity());
                    item.setUnitCost(request.getUnitCost());
                    return item;
                });
        when(purchaseOrderMapper.toResponse(any(PurchaseOrderEntity.class))).thenReturn(convertedResponse);
        when(purchaseOrderRepository.save(any(PurchaseOrderEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Nested
    @DisplayName("createPurchaseOrder")
    class Create {
        @Test
        @DisplayName("thành công: gán supplier / warehouse, status PENDING, item gắn product và PO")
        void createsPendingPurchaseOrderWithItems() {
            // given
            SupplierEntity supplier = supplier();
            WarehouseEntity warehouse = warehouse();
            ProductEntity productA = product(PRODUCT_A);
            ProductEntity productB = product(PRODUCT_B);
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.of(supplier));
            when(warehouseLookupService.findActiveByIdForShare(WAREHOUSE_ID)).thenReturn(Optional.of(warehouse));
            // 1 locking query for all products of the request
            when(productLookupService.findAllActiveByIdInForUpdate(Set.of(PRODUCT_A, PRODUCT_B)))
                    .thenReturn(List.of(productA, productB));
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 5, "10.00"), itemRequest(PRODUCT_B, 3, "2.50"));

            // when
            PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(request);

            // then
            ArgumentCaptor<PurchaseOrderEntity> saved = ArgumentCaptor.forClass(PurchaseOrderEntity.class);
            verify(purchaseOrderRepository).save(saved.capture());
            PurchaseOrderEntity po = saved.getValue();
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PENDING);
            assertThat(po.getSupplier()).isSameAs(supplier);
            assertThat(po.getWarehouse()).isSameAs(warehouse);
            assertThat(po.getReceivedAt()).isNull();
            assertThat(po.getReceivedBy()).isNull();
            assertThat(po.getPurchaseOrderItems()).hasSize(2);
            assertThat(po.getPurchaseOrderItems()).allSatisfy(item -> assertThat(item.getPurchaseOrder()).isSameAs(po));
            assertThat(po.getPurchaseOrderItems())
                    .extracting(item -> item.getProduct().getId(), PurchaseOrderItemEntity::getQuantity)
                    .containsExactly(
                            tuple(PRODUCT_A, 5),
                            tuple(PRODUCT_B, 3));
            assertThat(response).isSameAs(convertedResponse);
        }

        @Test
        @DisplayName("supplier không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void supplierNotFound() {
            // given
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.empty());
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 1, "1.00"));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.createPurchaseOrder(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Supplier not found")
                    .hasMessageContaining(SUPPLIER_ID);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("warehouse không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void warehouseNotFound() {
            // given
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.of(supplier()));
            when(warehouseLookupService.findActiveByIdForShare(WAREHOUSE_ID)).thenReturn(Optional.empty());
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 1, "1.00"));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.createPurchaseOrder(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Warehouse not found");
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("product không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void productNotFound() {
            // given
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.of(supplier()));
            when(warehouseLookupService.findActiveByIdForShare(WAREHOUSE_ID)).thenReturn(Optional.of(warehouse()));
            when(productLookupService.findAllActiveByIdInForUpdate(Set.of(PRODUCT_A))).thenReturn(List.of());
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 1, "1.00"));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.createPurchaseOrder(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Product not found")
                    .hasMessageContaining(PRODUCT_A);
            verify(purchaseOrderRepository, never()).save(any());
        }

        // Duplicate product inside one create request: pure input, checked by @UniqueProductIds in the controller
        // (UniqueProductIdsValidatorTest, PurchaseOrderControllerTest), no longer by the service
    }

    @Nested
    @DisplayName("addPurchaseOrderItem")
    class AddItem {
        @Test
        @DisplayName("PO PENDING -> thêm item, gắn product và PO, lưu lại")
        void addsItemToPendingPurchaseOrder() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            ProductEntity productB = product(PRODUCT_B);
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(productLookupService.findActiveByIdForUpdate(PRODUCT_B)).thenReturn(Optional.of(productB));

            // when
            PurchaseOrderResponse response = purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_B, 7, "3.00"));

            // then
            assertThat(po.getPurchaseOrderItems()).hasSize(2);
            PurchaseOrderItemEntity added = po.getPurchaseOrderItems().get(1);
            assertThat(added.getProduct()).isSameAs(productB);
            assertThat(added.getPurchaseOrder()).isSameAs(po);
            assertThat(added.getQuantity()).isEqualTo(7);
            assertThat(added.getUnitCost()).isEqualByComparingTo("3.00");
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PENDING);
            verify(purchaseOrderRepository).save(po);
            assertThat(response).isSameAs(convertedResponse);
        }

        @Test
        @DisplayName("PO không tồn tại -> ResourceNotFoundException (404)")
        void purchaseOrderNotFound() {
            // given
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_A, 1, "1.00")))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Purchase order not found")
                    .hasMessageContaining(PO_ID);
        }

        @Test
        @DisplayName("PO đã RECEIVED -> InvalidStateException (409) kèm status hiện tại trong data, không tra product")
        void receivedPurchaseOrderRejectsNewItem() {
            // given
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID))
                    .thenReturn(Optional.of(purchaseOrder(PurchaseOrderStatus.RECEIVED)));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_A, 1, "1.00")))
                    .isInstanceOf(InvalidStateException.class)
                    .extracting("data").asInstanceOf(InstanceOfAssertFactories.MAP)
                    .containsEntry("status", PurchaseOrderStatus.RECEIVED);
            verifyNoInteractions(productLookupService);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("product đã có trong PO -> BadRequestException (400)")
        void duplicateProductInPurchaseOrder() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_A, 1, "1.00")))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("Product already exists in this purchase order");
            assertThat(po.getPurchaseOrderItems()).hasSize(1);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("product không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void productNotFound() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(productLookupService.findActiveByIdForUpdate(PRODUCT_B)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_B, 1, "1.00")))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Product not found");
            assertThat(po.getPurchaseOrderItems()).isEmpty();
            verify(purchaseOrderRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("receivePurchaseOrder")
    class Receive {
        private final LocalDate expiry = LocalDate.now().plusMonths(6);

        @Test
        @DisplayName("PO không tồn tại -> ResourceNotFoundException (404)")
        void purchaseOrderNotFound() {
            // given
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(PO_ID);
            verifyNoInteractions(inventoryService, stockMovementService);
        }

        @Test
        @DisplayName("PO đã RECEIVED -> InvalidStateException (409) kèm status hiện tại trong data, không đụng tồn kho")
        void alreadyReceived() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.RECEIVED);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal))
                    .isInstanceOf(InvalidStateException.class)
                    .extracting("data").asInstanceOf(InstanceOfAssertFactories.MAP)
                    .containsEntry("status", PurchaseOrderStatus.RECEIVED);
            verifyNoInteractions(inventoryService, stockMovementService, userService);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("PO không có item -> BadRequestException (400)")
        void emptyPurchaseOrder() {
            // given
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID))
                    .thenReturn(Optional.of(purchaseOrder(PurchaseOrderStatus.PENDING)));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("Cannot receive purchase order without items");
            verifyNoInteractions(inventoryService, stockMovementService);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("thiếu lô cho 1 item của PO -> BadRequestException (400), không đụng tồn kho")
        void missingLotForItem() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_B), 2));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("Missing lot for product " + PRODUCT_B);
            verifyNoInteractions(inventoryService, stockMovementService);
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PENDING);
        }

        @Test
        @DisplayName("gửi lô cho product không có trong PO -> BadRequestException (400), không đụng tồn kho")
        void productNotInPurchaseOrder() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID,
                    receiveRequest(line(PRODUCT_A, "LOT-A", null), line("product-x", "LOT-X", null)), principal))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("Product product-x is not in this purchase order");
            verifyNoInteractions(inventoryService, stockMovementService);
        }

        @Test
        @DisplayName("user trong token không còn tồn tại -> dừng trước khi đụng tồn kho, PO vẫn PENDING")
        void unknownUserAbortsBeforeInventory() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(userService.findByUsername(USERNAME)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal))
                    .isInstanceOf(RuntimeException.class);
            verifyNoInteractions(inventoryService, stockMovementService);
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PENDING);
        }

        @Test
        @DisplayName("user trong token không còn tồn tại -> ResourceNotFoundException (404)")
        void unknownUserIsNotFound() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(userService.findByUsername(USERNAME)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("gửi sang Inventory 1 receipt mỗi item: lô / hạn từ request, số lượng từ item của PO")
        void sendsOneReceiptPerItem() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_B), 2));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(userService.findByUsername(USERNAME)).thenReturn(Optional.of(user()));

            // when: request lines in a different order than the PO items
            purchaseOrderService.receivePurchaseOrder(PO_ID,
                    receiveRequest(line(PRODUCT_B, "LOT-B", null), line(PRODUCT_A, "LOT-A", expiry)), principal);

            // then: totals and lots are upserted by InventoryService (see PurchaseOrderConcurrencyTest for MySQL)
            verify(inventoryService).receive(WAREHOUSE_ID, List.of(
                    new LotReceipt(PRODUCT_A, "LOT-A", expiry, 5),
                    new LotReceipt(PRODUCT_B, "LOT-B", null, 2)));
            verifyNoMoreInteractions(inventoryService);
        }

        @Test
        @DisplayName("ghi StockMovement IN cho từng item vào đúng lô, performedBy là user đang đăng nhập")
        void writesStockMovementPerItem() {
            // given
            WarehouseEntity warehouse = warehouse();
            ProductEntity productA = product(PRODUCT_A);
            ProductEntity productB = product(PRODUCT_B);
            InventoryLotEntity lotA = new InventoryLotEntity();
            InventoryLotEntity lotB = new InventoryLotEntity();
            UserEntity user = user();
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.setWarehouse(warehouse);
            po.getPurchaseOrderItems().add(item(po, productA, 5));
            po.getPurchaseOrderItems().add(item(po, productB, 2));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(userService.findByUsername(USERNAME)).thenReturn(Optional.of(user));
            when(inventoryService.receive(eq(WAREHOUSE_ID), any())).thenReturn(Map.of(PRODUCT_A, lotA, PRODUCT_B, lotB));

            // when
            purchaseOrderService.receivePurchaseOrder(PO_ID,
                    receiveRequest(line(PRODUCT_A, "LOT-A", null), line(PRODUCT_B, "LOT-B", null)), principal);

            // then
            ArgumentCaptor<ProductEntity> products = ArgumentCaptor.forClass(ProductEntity.class);
            ArgumentCaptor<InventoryLotEntity> lots = ArgumentCaptor.forClass(InventoryLotEntity.class);
            ArgumentCaptor<Integer> quantities = ArgumentCaptor.forClass(Integer.class);
            verify(stockMovementService, times(2)).recordInboundMovement(
                    products.capture(), eq(warehouse), lots.capture(),
                    eq(user), quantities.capture(),
                    eq("Receive purchase order " + PO_ID));
            assertThat(products.getAllValues()).containsExactly(productA, productB);
            assertThat(lots.getAllValues()).containsExactly(lotA, lotB);
            assertThat(quantities.getAllValues()).containsExactly(5, 2);
        }

        @Test
        @DisplayName("lô đã có với hạn khác (Inventory ném 409) -> lỗi đi thẳng ra, không ghi StockMovement, PO vẫn PENDING")
        void lotExpiryMismatchStopsReceive() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(userService.findByUsername(USERNAME)).thenReturn(Optional.of(user()));
            when(inventoryService.receive(eq(WAREHOUSE_ID), any()))
                    .thenThrow(new InvalidStateException("Lot LOT-A of product product-a already exists with a different expiry date"));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", expiry)), principal))
                    .isInstanceOf(InvalidStateException.class);
            verifyNoInteractions(stockMovementService);
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PENDING);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("thành công: status RECEIVED, receivedAt = now, receivedBy tra theo principal.getName()")
        void marksPurchaseOrderReceived() {
            // given
            UserEntity user = user();
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, product(PRODUCT_A), 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(userService.findByUsername(USERNAME)).thenReturn(Optional.of(user));
            LocalDateTime before = LocalDateTime.now();

            // when
            PurchaseOrderResponse response = purchaseOrderService.receivePurchaseOrder(PO_ID, receiveRequest(line(PRODUCT_A, "LOT-A", null)), principal);

            // then
            verify(userService).findByUsername(USERNAME);
            verify(purchaseOrderRepository).save(po);
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);
            assertThat(po.getReceivedBy()).isSameAs(user);
            assertThat(po.getReceivedAt()).isNotNull().isAfterOrEqualTo(before).isBeforeOrEqualTo(LocalDateTime.now());
            assertThat(response).isSameAs(convertedResponse);
        }
    }

    @Nested
    @DisplayName("findPurchaseOrderById")
    class FindById {
        @Test
        @DisplayName("không tồn tại -> ResourceNotFoundException (404)")
        void notFound() {
            // given
            when(purchaseOrderRepository.findById(PO_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.findPurchaseOrderById(PO_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("tồn tại -> trả response từ mapper")
        void found() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            when(purchaseOrderRepository.findById(PO_ID)).thenReturn(Optional.of(po));

            // when
            PurchaseOrderResponse response = purchaseOrderService.findPurchaseOrderById(PO_ID);

            // then
            assertThat(response).isSameAs(convertedResponse);
            verify(purchaseOrderMapper).toResponse(po);
        }
    }

    // ---------- fixtures ----------

    private static SupplierEntity supplier() {
        SupplierEntity supplier = new SupplierEntity();
        supplier.setId(SUPPLIER_ID);
        supplier.setName("ACME");
        return supplier;
    }

    private static WarehouseEntity warehouse() {
        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setId(WAREHOUSE_ID);
        warehouse.setWarehouseCode("WH-001");
        return warehouse;
    }

    private static ProductEntity product(String id) {
        ProductEntity product = new ProductEntity();
        product.setId(id);
        product.setProductCode("CODE-" + id);
        return product;
    }

    private static UserEntity user() {
        UserEntity user = new UserEntity();
        user.setId("user-1");
        user.setUsername(USERNAME);
        return user;
    }

    private static PurchaseOrderEntity purchaseOrder(PurchaseOrderStatus status) {
        PurchaseOrderEntity po = new PurchaseOrderEntity();
        po.setId(PO_ID);
        po.setStatus(status);
        po.setSupplier(supplier());
        po.setWarehouse(warehouse());
        return po;
    }

    private static PurchaseOrderItemEntity item(PurchaseOrderEntity po, ProductEntity product, int quantity) {
        PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
        item.setPurchaseOrder(po);
        item.setProduct(product);
        item.setQuantity(quantity);
        item.setUnitCost(BigDecimal.ONE);
        return item;
    }

    private static PurchaseOrderItemRequest itemRequest(String productId, int quantity, String unitCost) {
        PurchaseOrderItemRequest request = new PurchaseOrderItemRequest();
        request.setProductId(productId);
        request.setQuantity(quantity);
        request.setUnitCost(new BigDecimal(unitCost));
        return request;
    }

    private static ReceiveItemRequest line(String productId, String lotNumber, LocalDate expiryDate) {
        ReceiveItemRequest line = new ReceiveItemRequest();
        line.setProductId(productId);
        line.setLotNumber(lotNumber);
        line.setExpiryDate(expiryDate);
        return line;
    }

    private static ReceivePurchaseOrderRequest receiveRequest(ReceiveItemRequest... lines) {
        ReceivePurchaseOrderRequest request = new ReceivePurchaseOrderRequest();
        request.setItems(new ArrayList<>(List.of(lines)));
        return request;
    }

    private static PurchaseOrderRequest poRequest(PurchaseOrderItemRequest... items) {
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(SUPPLIER_ID);
        request.setWarehouseId(WAREHOUSE_ID);
        request.setItems(new ArrayList<>(List.of(items)));
        return request;
    }
}
