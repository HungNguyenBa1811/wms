package com.hung.wms.purchaseorder.controller;

import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.purchaseorder.dto.internal.ReceivePurchaseOrderCommand;
import com.hung.wms.purchaseorder.dto.response.ReceivedByResponse;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.web.ControllerSliceTestSupport;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.service.PurchaseOrderReceiptService;
import com.hung.wms.purchaseorder.service.PurchaseOrderService;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PurchaseOrderController.class)
@WithMockUser(username = "buyer", roles = "PURCHASING_STAFF")
@DisplayName("PurchaseOrderController (@WebMvcTest)")
class PurchaseOrderControllerTest extends ControllerSliceTestSupport {
    private static final String PO_ID = "po-1";
    private static final UUID REQUEST_KEY = UUID.randomUUID();
    private static final String RECEIVE_BODY = """
            {"items": [{"productId": "product-1", "lotNumber": "LOT-2026-001", "expiryDate": "2999-06-30"}]}
            """;
    private static final String VALID_BODY = """
            {"supplierId": "supplier-1", "warehouseId": "warehouse-1",
             "items": [{"productId": "product-1", "quantity": 5, "unitCost": 10.00}]}
            """;

    @MockitoBean
    private PurchaseOrderService purchaseOrderService;

    @MockitoBean
    private PurchaseOrderReceiptService receiptService;

    @Test
    void purchasingCannotReceiveOrReconcile() throws Exception {
        for (String suffix : new String[]{"", "/retry", "/reconcile"}) {
            mockMvc.perform(post("/api/purchase-orders/po-1/receive" + suffix))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(purchaseOrderService, receiptService);
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    void warehouseCannotCreateOrEditOrders() throws Exception {
        mockMvc.perform(post("/api/purchase-orders")).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/purchase-orders/po-1/items")).andExpect(status().isForbidden());
        verifyNoInteractions(purchaseOrderService, receiptService);
    }

    @Test
    @DisplayName("POST /api/purchase-orders hợp lệ -> 200, body là PurchaseOrderResponse")
    void createPurchaseOrder() throws Exception {
        // given
        when(purchaseOrderService.createPurchaseOrder(any(PurchaseOrderRequest.class), any())).thenReturn(response("PENDING"));

        // when / then
        mockMvc.perform(post("/api/purchase-orders").header("Idempotency-Key", REQUEST_KEY)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PO_ID))
                .andExpect(jsonPath("$.status").value("PENDING"));
        ArgumentCaptor<PurchaseOrderRequest> request = ArgumentCaptor.forClass(PurchaseOrderRequest.class);
        verify(purchaseOrderService).createPurchaseOrder(request.capture(), eq(REQUEST_KEY));
        assertThat(request.getValue().getItems()).hasSize(1);
        assertThat(request.getValue().getItems().get(0).getQuantity()).isEqualTo(5);
    }

    @Test
    @DisplayName("POST /api/purchase-orders Idempotency-Key không phải UUID -> 400, không gọi service")
    void createWithMalformedKey() throws Exception {
        mockMvc.perform(post("/api/purchase-orders").header("Idempotency-Key", "abc")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(purchaseOrderService);
    }

    @Test
    @DisplayName("POST /api/purchase-orders quantity <= 0, unitCost < 0 -> 400 detail theo từng item")
    void createWithInvalidItems() throws Exception {
        // given
        String body = """
                {"supplierId": "supplier-1", "warehouseId": "warehouse-1",
                 "items": [{"productId": "product-1", "quantity": 0, "unitCost": -1}]}
                """;

        // when / then
        mockMvc.perform(post("/api/purchase-orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(errorResponse(400, "Validation failed", "/api/purchase-orders"))
                .andExpect(jsonPath("$.detail", containsInAnyOrder(
                        "items[0].quantity: Quantity must be greater than 0",
                        "items[0].unitCost: Unit cost must not be negative")));
        verifyNoInteractions(purchaseOrderService);
    }

    @Test
    @DisplayName("Accept-Language: vi -> message và detail tiếng Việt, tên field giữ nguyên")
    void createWithInvalidItemsInVietnamese() throws Exception {
        String body = """
                {"supplierId": "supplier-1", "warehouseId": "warehouse-1",
                 "items": [{"productId": "product-1", "quantity": 0, "unitCost": 0.123}]}
                """;

        mockMvc.perform(post("/api/purchase-orders").header("Accept-Language", "vi")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(errorResponse(400, "Dữ liệu không hợp lệ", "/api/purchase-orders"))
                .andExpect(jsonPath("$.detail", containsInAnyOrder(
                        "items[0].quantity: Số lượng phải lớn hơn 0",
                        "items[0].unitCost: Đơn giá chỉ được có tối đa 13 chữ số phần nguyên và 2 chữ số thập phân")));
    }

    @Test
    @DisplayName("POST /api/purchase-orders không có item -> 400")
    void createWithoutItems() throws Exception {
        // given
        String body = """
                {"supplierId": "supplier-1", "warehouseId": "warehouse-1", "items": []}
                """;

        // when / then
        mockMvc.perform(post("/api/purchase-orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(errorResponse(400, "Validation failed", "/api/purchase-orders"))
                .andExpect(jsonPath("$.detail[0]").value("items: Purchase order must have at least one item"));
        verifyNoInteractions(purchaseOrderService);
    }

    @Test
    @DisplayName("POST /api/purchase-orders supplier không tồn tại -> 404")
    void createWithMissingSupplier() throws Exception {
        // given
        when(purchaseOrderService.createPurchaseOrder(any(PurchaseOrderRequest.class), any()))
                .thenThrow(new ResourceNotFoundException("supplier.notFound", "supplier-1"));

        // when / then
        mockMvc.perform(post("/api/purchase-orders").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(errorResponse(404, "Supplier not found with id: supplier-1", "/api/purchase-orders"));
    }

    @Test
    @DisplayName("POST /api/purchase-orders trùng product trong request -> 400 Validation failed, detail chỉ ra items, không gọi service")
    void createWithDuplicateProduct() throws Exception {
        // given
        String body = """
                {"supplierId": "supplier-1", "warehouseId": "warehouse-1",
                 "items": [{"productId": "product-1", "quantity": 5, "unitCost": 10.00},
                           {"productId": "product-1", "quantity": 2, "unitCost": 10.00}]}
                """;

        // when / then
        mockMvc.perform(post("/api/purchase-orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(errorResponse(400, "Validation failed", "/api/purchase-orders"))
                .andExpect(jsonPath("$.detail[0]").value("items: Each product can appear only once in a purchase order"));
        verifyNoInteractions(purchaseOrderService);
    }

    @Test
    @DisplayName("POST /api/purchase-orders/{id}/items vào PO RECEIVED -> 409, data có status hiện tại")
    void addItemToReceivedPurchaseOrder() throws Exception {
        // given
        when(purchaseOrderService.addPurchaseOrderItem(eq(PO_ID), any(PurchaseOrderItemRequest.class)))
                .thenThrow(new InvalidStateException("order.addItemNotPending", Map.of("purchaseOrderId", PO_ID, "status", "RECEIVED")));

        // when / then
        mockMvc.perform(post("/api/purchase-orders/{id}/items", PO_ID).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": \"product-2\", \"quantity\": 1, \"unitCost\": 0}"))
                .andExpect(errorResponse(409, "Cannot add item: purchase order is not PENDING",
                        "/api/purchase-orders/po-1/items"))
                .andExpect(jsonPath("$.data.purchaseOrderId").value(PO_ID))
                .andExpect(jsonPath("$.data.status").value("RECEIVED"));
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/purchase-orders/{id}/receive -> 202 RECEIVING, service nhận user đăng nhập lấy từ token (id + username)")
    void receivePurchaseOrder() throws Exception {
        // given
        when(receiptService.receive(any(ReceivePurchaseOrderCommand.class))).thenReturn(response("RECEIVING"));

        // when / then
        // principal as JwtAuthenticationFilter sets it: AuthenticatedUser read from the token claims
        AuthenticatedUser staff = new AuthenticatedUser("user-2", "staff", "WAREHOUSE_STAFF");
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", PO_ID).contentType(MediaType.APPLICATION_JSON).content(RECEIVE_BODY)
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                staff, null, AuthorityUtils.createAuthorityList("ROLE_WAREHOUSE_STAFF")))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("RECEIVING"));
        var command = ArgumentCaptor.forClass(ReceivePurchaseOrderCommand.class);
        verify(receiptService).receive(command.capture());
        assertThat(command.getValue().orderId()).isEqualTo(PO_ID);
        assertThat(command.getValue().receiver()).isEqualTo(staff);
        assertThat(command.getValue().items()).singleElement().satisfies(line -> {
            assertThat(line.getProductId()).isEqualTo("product-1");
            assertThat(line.getLotNumber()).isEqualTo("LOT-2026-001");
            assertThat(line.getExpiryDate()).isEqualTo(LocalDate.of(2999, 6, 30));
        });
    }

    @Test
    @DisplayName("POST /api/purchase-orders/{id}/receive/retry -> 202, gửi với user đăng nhập")
    void retryReceipt() throws Exception {
        AuthenticatedUser staff = new AuthenticatedUser("user-2", "staff", "WAREHOUSE_STAFF");
        when(receiptService.retry(PO_ID, staff)).thenReturn(response("RECEIVING"));

        mockMvc.perform(post("/api/purchase-orders/{id}/receive/retry", PO_ID)
                        .with(authentication(UsernamePasswordAuthenticationToken.authenticated(
                                staff, null, AuthorityUtils.createAuthorityList("ROLE_WAREHOUSE_STAFF")))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("RECEIVING"));
    }

    @Test
    @DisplayName("POST /api/purchase-orders/{id}/receive/reconcile: WAREHOUSE_STAFF -> 403, ADMIN -> 200")
    void reconcileNeedsAdminOrManager() throws Exception {
        when(receiptService.reconcile(PO_ID)).thenReturn(response("PENDING"));

        mockMvc.perform(post("/api/purchase-orders/{id}/receive/reconcile", PO_ID).with(user("staff").roles("WAREHOUSE_STAFF")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(purchaseOrderService, receiptService);
        mockMvc.perform(post("/api/purchase-orders/{id}/receive/reconcile", PO_ID).with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/purchase-orders/{id}/receive/reconcile", PO_ID).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/purchase-orders/{id}/receive không có body -> 400, không gọi service")
    void receiveWithoutBody() throws Exception {
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", PO_ID))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(purchaseOrderService, receiptService);
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/purchase-orders/{id}/receive thiếu lotNumber, hạn đã qua, trùng product -> 400 Validation failed, không gọi service")
    void receiveWithInvalidLines() throws Exception {
        // given
        String body = """
                {"items": [{"productId": "product-1", "expiryDate": "2000-01-01"},
                           {"productId": "product-1", "lotNumber": "LOT-1"}]}
                """;

        // when / then
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", PO_ID).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(errorResponse(400, "Validation failed", "/api/purchase-orders/po-1/receive"))
                .andExpect(jsonPath("$.detail", containsInAnyOrder(
                        "items[0].lotNumber: Lot number is required",
                        "items[0].expiryDate: Expiry date must not be in the past",
                        "items: Each product can appear only once when receiving")));
        verifyNoInteractions(purchaseOrderService, receiptService);
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/purchase-orders/{id}/receive items rỗng -> 400 Validation failed")
    void receiveWithEmptyItems() throws Exception {
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", PO_ID).contentType(MediaType.APPLICATION_JSON).content("{\"items\": []}"))
                .andExpect(errorResponse(400, "Validation failed", "/api/purchase-orders/po-1/receive"))
                .andExpect(jsonPath("$.detail[0]").value("items: Receive must list the lot of every item"));
        verifyNoInteractions(purchaseOrderService, receiptService);
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/purchase-orders/{id}/receive lần hai -> 409, data có status hiện tại")
    void receiveTwice() throws Exception {
        // given
        when(receiptService.receive(any(ReceivePurchaseOrderCommand.class)))
                .thenThrow(new InvalidStateException("order.receiveNotPending", Map.of("purchaseOrderId", PO_ID, "status", "RECEIVED")));

        // when / then
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", PO_ID).contentType(MediaType.APPLICATION_JSON).content(RECEIVE_BODY))
                .andExpect(errorResponse(409, "Cannot receive: purchase order is not PENDING",
                        "/api/purchase-orders/po-1/receive"))
                .andExpect(jsonPath("$.data.purchaseOrderId").value(PO_ID))
                .andExpect(jsonPath("$.data.status").value("RECEIVED"));
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("POST /api/purchase-orders/{id}/receive PO rỗng -> 400")
    void receiveEmpty() throws Exception {
        // given
        when(receiptService.receive(any(ReceivePurchaseOrderCommand.class)))
                .thenThrow(new BadRequestException("order.receiveWithoutItems"));

        // when / then
        mockMvc.perform(post("/api/purchase-orders/{id}/receive", PO_ID).contentType(MediaType.APPLICATION_JSON).content(RECEIVE_BODY))
                .andExpect(errorResponse(400, "Cannot receive purchase order without items",
                        "/api/purchase-orders/po-1/receive"));
    }

    @Test
    @DisplayName("GET /api/purchase-orders/{id} không tồn tại -> 404")
    void getNotFound() throws Exception {
        // given
        when(purchaseOrderService.findPurchaseOrderById("missing"))
                .thenThrow(new ResourceNotFoundException("order.notFound", "missing"));

        // when / then
        mockMvc.perform(get("/api/purchase-orders/missing"))
                .andExpect(errorResponse(404, "Purchase order not found with id: missing",
                        "/api/purchase-orders/missing"));
    }

    @Test
    @DisplayName("GET /api/purchase-orders?status=FOO -> 400 status: invalid value 'FOO'")
    void listWithInvalidStatus() throws Exception {
        mockMvc.perform(get("/api/purchase-orders").param("status", "FOO"))
                .andExpect(errorResponse(400, "Validation failed", "/api/purchase-orders"))
                .andExpect(jsonPath("$.detail[0]").value("status: invalid value 'FOO'"));
        verifyNoInteractions(purchaseOrderService, receiptService);
    }

    @Test
    @DisplayName("POST /api/purchase-orders body rỗng -> 400 Request body is missing or malformed")
    void createWithoutBody() throws Exception {
        mockMvc.perform(post("/api/purchase-orders").contentType(MediaType.APPLICATION_JSON))
                .andExpect(errorResponse(400, "Request body is missing or malformed", "/api/purchase-orders"));
    }

    private static PurchaseOrderResponse response(String status) {
        PurchaseOrderResponse response = new PurchaseOrderResponse();
        response.setId(PO_ID);
        response.setStatus(status);
        if ("RECEIVED".equals(status)) {
            response.setReceivedBy(new ReceivedByResponse("user-2", "staff"));
        }
        return response;
    }
}
