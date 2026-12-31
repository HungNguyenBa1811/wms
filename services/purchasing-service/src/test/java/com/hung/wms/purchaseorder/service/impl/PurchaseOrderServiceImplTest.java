package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.service.CreateRequestService;
import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.service.OrderReferenceService;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionCallback;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.supplier.service.SupplierLookupService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    @Mock
    private PurchaseOrderRepository purchaseOrderRepository;
    @Mock
    private SupplierLookupService supplierLookupService;
    @Mock
    private OrderReferenceService orderReferenceService;
    @Mock
    private CatalogClient catalog;
    @Mock
    private InventoryClient inventory;
    @Mock
    private TransactionTemplate transaction;
    @Mock
    private CreateRequestService createRequestService;
    @Mock
    private PurchaseOrderMapper purchaseOrderMapper;

    @InjectMocks
    private PurchaseOrderServiceImpl purchaseOrderService;

    private final PurchaseOrderResponse convertedResponse = new PurchaseOrderResponse();

    @BeforeEach
    void stubMapper() {
        when(orderReferenceService.hold(any(), any())).thenAnswer(call -> call.<Supplier<?>>getArgument(1).get());
        when(createRequestService.run(any(), any(), any(), any(), any())).thenAnswer(call -> call.<Supplier<?>>getArgument(2).get());
        when(transaction.execute(any())).thenAnswer(call ->
                call.<TransactionCallback<?>>getArgument(0).doInTransaction(null));
        when(purchaseOrderMapper.toEntity(any(PurchaseOrderRequest.class)))
                .thenAnswer(invocation -> new PurchaseOrderEntity());
        when(purchaseOrderMapper.toItemEntity(any(PurchaseOrderItemRequest.class)))
                .thenAnswer(invocation -> {
                    PurchaseOrderItemRequest request = invocation.getArgument(0);
                    PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
                    item.setProductId(request.getProductId());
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
            String productA = PRODUCT_A;
            String productB = PRODUCT_B;
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.of(supplier));
            when(inventory.activeWarehouse(WAREHOUSE_ID)).thenReturn(true);
            // One batch request to Catalog
            when(catalog.activeIds(Set.of(PRODUCT_A, PRODUCT_B)))
                    .thenReturn(Set.of(productA, productB));
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 5, "10.00"), itemRequest(PRODUCT_B, 3, "2.50"));

            // when
            PurchaseOrderResponse response = purchaseOrderService.createPurchaseOrder(request, null);

            // then
            ArgumentCaptor<PurchaseOrderEntity> saved = ArgumentCaptor.forClass(PurchaseOrderEntity.class);
            verify(purchaseOrderRepository).save(saved.capture());
            PurchaseOrderEntity po = saved.getValue();
            assertThat(po.getStatus()).isEqualTo(PurchaseOrderStatus.PENDING);
            assertThat(po.getSupplier()).isSameAs(supplier);
            assertThat(po.getWarehouseId()).isEqualTo(WAREHOUSE_ID);
            assertThat(po.getReceivedAt()).isNull();
            assertThat(po.getReceivedById()).isNull();
            assertThat(po.getPurchaseOrderItems()).hasSize(2);
            assertThat(po.getPurchaseOrderItems()).allSatisfy(item -> assertThat(item.getPurchaseOrder()).isSameAs(po));
            assertThat(po.getPurchaseOrderItems())
                    .extracting(item -> item.getProductId(), PurchaseOrderItemEntity::getQuantity)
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
            assertThatThrownBy(() -> purchaseOrderService.createPurchaseOrder(request, null))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("supplier.notFound")
                    .hasMessageContaining(SUPPLIER_ID);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("warehouse không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void warehouseNotFound() {
            // given
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.of(supplier()));
            when(inventory.activeWarehouse(WAREHOUSE_ID)).thenReturn(false);
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 1, "1.00"));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.createPurchaseOrder(request, null))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("warehouse.notFound");
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("product không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void productNotFound() {
            // given
            when(supplierLookupService.findActiveByIdForShare(SUPPLIER_ID)).thenReturn(Optional.of(supplier()));
            when(inventory.activeWarehouse(WAREHOUSE_ID)).thenReturn(true);
            when(catalog.activeIds(Set.of(PRODUCT_A))).thenReturn(Set.of());
            PurchaseOrderRequest request = poRequest(itemRequest(PRODUCT_A, 1, "1.00"));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.createPurchaseOrder(request, null))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("product.notFound")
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
            po.getPurchaseOrderItems().add(item(po, PRODUCT_A, 5));
            String productB = PRODUCT_B;
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(catalog.activeIds(Set.of(PRODUCT_B))).thenReturn(Set.of(productB));

            // when
            PurchaseOrderResponse response = purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_B, 7, "3.00"));

            // then
            assertThat(po.getPurchaseOrderItems()).hasSize(2);
            PurchaseOrderItemEntity added = po.getPurchaseOrderItems().get(1);
            assertThat(added.getProductId()).isEqualTo(productB);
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
                    .hasMessageContaining("order.notFound")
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
            verifyNoInteractions(catalog);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("product đã có trong PO -> BadRequestException (400)")
        void duplicateProductInPurchaseOrder() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            po.getPurchaseOrderItems().add(item(po, PRODUCT_A, 5));
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_A, 1, "1.00")))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("order.productExists");
            assertThat(po.getPurchaseOrderItems()).hasSize(1);
            verify(purchaseOrderRepository, never()).save(any());
        }

        @Test
        @DisplayName("product không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void productNotFound() {
            // given
            PurchaseOrderEntity po = purchaseOrder(PurchaseOrderStatus.PENDING);
            when(purchaseOrderRepository.findByIdForUpdate(PO_ID)).thenReturn(Optional.of(po));
            when(catalog.activeIds(Set.of(PRODUCT_B))).thenReturn(Set.of());

            // when / then
            assertThatThrownBy(() -> purchaseOrderService.addPurchaseOrderItem(PO_ID, itemRequest(PRODUCT_B, 1, "1.00")))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("product.notFound");
            assertThat(po.getPurchaseOrderItems()).isEmpty();
            verify(purchaseOrderRepository, never()).save(any());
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

    private static PurchaseOrderEntity purchaseOrder(PurchaseOrderStatus status) {
        PurchaseOrderEntity po = new PurchaseOrderEntity();
        po.setId(PO_ID);
        po.setStatus(status);
        po.setSupplier(supplier());
        po.setWarehouseId(WAREHOUSE_ID);
        return po;
    }

    private static PurchaseOrderItemEntity item(PurchaseOrderEntity po, String product, int quantity) {
        PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
        item.setPurchaseOrder(po);
        item.setProductId(product);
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

    private static PurchaseOrderRequest poRequest(PurchaseOrderItemRequest... items) {
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(SUPPLIER_ID);
        request.setWarehouseId(WAREHOUSE_ID);
        request.setItems(new ArrayList<>(List.of(items)));
        return request;
    }
}
