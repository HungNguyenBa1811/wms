package com.hung.wms.purchaseorder;

import com.hung.wms.purchaseorder.client.CatalogClient;
import com.hung.wms.purchaseorder.client.InventoryClient;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderItemResponse;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

// Not transactional: each read has to come from the database, not from the persistence context
@SpringBootTest
@ActiveProfiles("test")
class PurchaseOrderItemOrderTest {
    private static final List<String> ENTERED = List.of("p-7", "p-2", "p-9", "p-1", "p-8", "p-3", "p-6");

    @Autowired
    private PurchaseOrderService purchaseOrderService;
    @Autowired
    private JdbcTemplate jdbc;
    @MockitoBean
    private CatalogClient catalog;
    @MockitoBean
    private InventoryClient inventory;

    @BeforeEach
    void setUp() {
        when(inventory.activeWarehouse(anyString())).thenReturn(true);
        when(catalog.activeIds(anySet())).thenAnswer(returnsFirstArg());
        jdbc.update("INSERT INTO suppliers (id, name, is_deleted, created_at) VALUES ('s-order', 'Order', FALSE, NOW())");
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM purchase_order_items WHERE purchase_order_id IN (SELECT id FROM purchase_orders WHERE supplier_id = 's-order')");
        jdbc.update("DELETE FROM purchase_orders WHERE supplier_id = 's-order'");
        jdbc.update("DELETE FROM suppliers WHERE id = 's-order'");
    }

    @Test
    void itemsKeepTheOrderTheyWereEnteredInAndLaterOnesComeLast() {
        String first = create(ENTERED);
        String second = create(List.of("p-5", "p-4"));
        assertThat(products(purchaseOrderService.findPurchaseOrderById(first))).isEqualTo(ENTERED);

        purchaseOrderService.addPurchaseOrderItem(first, item("p-5"));
        purchaseOrderService.addPurchaseOrderItem(first, item("p-0"));
        List<String> all = Stream.concat(ENTERED.stream(), Stream.of("p-5", "p-0")).toList();
        assertThat(products(purchaseOrderService.findPurchaseOrderById(first))).isEqualTo(all);

        PurchaseOrderSearchRequest search = new PurchaseOrderSearchRequest();
        search.setSupplierId("s-order");
        List<PurchaseOrderResponse> newestFirst = purchaseOrderService
                .findAllPurchaseOrders(search, PageRequest.of(0, 20, Sort.by("createdAt").descending())).getContent();
        assertThat(newestFirst).extracting(PurchaseOrderResponse::getId).containsExactly(second, first);
        assertThat(products(newestFirst.get(0))).containsExactly("p-5", "p-4");
        assertThat(products(newestFirst.get(1))).isEqualTo(all);
    }

    @Test
    void itemsFromBeforeTheColumnAreSortedByCreationAndStayBeforeNewOnes() {
        String id = create(List.of("p-2", "p-1"));
        jdbc.update("UPDATE purchase_order_items SET line_number = 0, created_at = TIMESTAMP '2026-12-01 10:00:00' WHERE purchase_order_id = ? AND product_id = 'p-1'", id);
        jdbc.update("UPDATE purchase_order_items SET line_number = 0, created_at = TIMESTAMP '2026-12-01 11:00:00' WHERE purchase_order_id = ? AND product_id = 'p-2'", id);

        purchaseOrderService.addPurchaseOrderItem(id, item("p-0"));

        assertThat(products(purchaseOrderService.findPurchaseOrderById(id))).containsExactly("p-1", "p-2", "p-0");
    }

    private String create(List<String> productIds) {
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId("s-order");
        request.setWarehouseId("w-1");
        request.setItems(productIds.stream().map(this::item).toList());
        PurchaseOrderResponse created = purchaseOrderService.createPurchaseOrder(request, null);
        assertThat(products(created)).isEqualTo(productIds);
        return created.getId();
    }

    private PurchaseOrderItemRequest item(String productId) {
        PurchaseOrderItemRequest item = new PurchaseOrderItemRequest();
        item.setProductId(productId);
        item.setQuantity(1);
        item.setUnitCost(BigDecimal.ONE);
        return item;
    }

    private List<String> products(PurchaseOrderResponse order) {
        return order.getItems().stream().map(PurchaseOrderItemResponse::getProductId).toList();
    }
}
