package com.hung.wms.common.service.impl;

import com.hung.wms.common.exception.RequestKeyReusedException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.repository.CreateRequestRepository;
import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.repository.PurchaseOrderRepository;
import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import com.hung.wms.supplier.dto.request.SupplierRequest;
import com.hung.wms.supplier.repository.SupplierRepository;
import com.hung.wms.supplier.service.SupplierService;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Gửi lại request tạo mới")
class CreateRequestServiceImplTest {
    private final UUID key = UUID.randomUUID();

    @Autowired
    private PurchaseOrderService orders;
    @Autowired
    private SupplierService suppliers;
    @Autowired
    private PurchaseOrderRepository orderRepository;
    @Autowired
    private SupplierRepository supplierRepository;
    @Autowired
    private CreateRequestRepository requestRepository;
    @MockitoBean
    private CatalogClient catalog;
    @MockitoBean
    private InventoryClient inventory;

    private String supplierId;

    @BeforeEach
    void setUp() {
        when(inventory.activeWarehouse(anyString())).thenReturn(true);
        when(catalog.activeIds(anySet())).thenAnswer(returnsFirstArg());
        supplierId = suppliers.createSupplier(supplier("ACME"), null).getId();
    }

    @AfterEach
    void clean() {
        orderRepository.deleteAll();
        supplierRepository.deleteAll();
        requestRepository.deleteAll();
    }

    @Test
    @DisplayName("cùng khóa, cùng nội dung: trả lại đơn cũ dù đơn đã được thêm sản phẩm")
    void returnsTheFirstOrder() {
        String id = orders.createPurchaseOrder(order(5), key).getId();
        orders.addPurchaseOrderItem(id, item("product-2", 1));

        var repeated = orders.createPurchaseOrder(order(5), key);

        assertThat(repeated.getId()).isEqualTo(id);
        assertThat(repeated.getItems()).hasSize(2);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("cùng khóa, khác nội dung: 409, không tạo đơn thứ hai")
    void rejectsDifferentData() {
        orders.createPurchaseOrder(order(5), key);

        assertThatThrownBy(() -> orders.createPurchaseOrder(order(6), key)).isInstanceOf(RequestKeyReusedException.class);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("lần đầu bị từ chối: khóa dùng lại được cho nội dung đã sửa")
    void aRejectedRequestFreesItsKey() {
        when(catalog.activeIds(anySet())).thenReturn(Set.of());
        assertThatThrownBy(() -> orders.createPurchaseOrder(order(5), key)).isInstanceOf(ResourceNotFoundException.class);

        when(catalog.activeIds(anySet())).thenAnswer(returnsFirstArg());
        orders.createPurchaseOrder(order(6), key);
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("khác khóa hoặc không có khóa: hai đơn giống nhau vẫn được tạo")
    void identicalOrdersAreAllowed() {
        orders.createPurchaseOrder(order(5), key);
        orders.createPurchaseOrder(order(5), UUID.randomUUID());
        orders.createPurchaseOrder(order(5), null);
        assertThat(orderRepository.count()).isEqualTo(3);
    }

    @Test
    @DisplayName("nhà cung cấp: gửi lại không tạo thêm")
    void returnsTheFirstSupplier() {
        String id = suppliers.createSupplier(supplier("Globex"), key).getId();

        assertThat(suppliers.createSupplier(supplier("Globex"), key).getId()).isEqualTo(id);
        assertThat(supplierRepository.count()).isEqualTo(2);
    }

    private PurchaseOrderRequest order(int quantity) {
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId(supplierId);
        request.setWarehouseId("warehouse-1");
        request.getItems().add(item("product-1", quantity));
        return request;
    }

    private static PurchaseOrderItemRequest item(String productId, int quantity) {
        PurchaseOrderItemRequest item = new PurchaseOrderItemRequest();
        item.setProductId(productId);
        item.setQuantity(quantity);
        item.setUnitCost(BigDecimal.ONE);
        return item;
    }

    private static SupplierRequest supplier(String name) {
        SupplierRequest request = new SupplierRequest();
        request.setName(name);
        return request;
    }
}
