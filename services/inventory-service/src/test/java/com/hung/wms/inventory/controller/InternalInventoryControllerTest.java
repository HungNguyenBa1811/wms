package com.hung.wms.inventory.controller;

import com.hung.wms.common.config.ReceiptProperties;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.common.exception.LotExpiryMismatchException;
import com.hung.wms.common.security.SecurityAuditorAware;
import com.hung.wms.common.web.ControllerSliceTestSupport;
import com.hung.wms.inventory.service.InboundReceiptService;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternalInventoryController.class)
@EnableConfigurationProperties(ReceiptProperties.class)
class InternalInventoryControllerTest extends ControllerSliceTestSupport {
    private static final String KEY = "test-only-receipt-key-never-use-outside-tests";

    @MockitoBean
    private InventoryService inventory;
    @MockitoBean
    private InboundReceiptService receipts;
    @MockitoBean
    private WarehouseLookupService warehouses;

    @Test
    void receiptKeyIsEnoughAndStockIsRecordedUnderTheReceiver() throws Exception {
        AtomicReference<String> auditor = new AtomicReference<>();
        doAnswer(call -> {
            auditor.set(new SecurityAuditorAware().getCurrentAuditor().orElse(null));
            return null;
        }).when(receipts).receive(any());

        mockMvc.perform(receipt().header("X-WMS-Receipt-Key", KEY))
                .andExpect(status().isOk()).andExpect(content().string("po-1"));
        assertThat(auditor.get()).isEqualTo("staff");
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void userTokenWithoutTheKeyIsRejected() throws Exception {
        mockMvc.perform(receipt()).andExpect(status().isForbidden());
        mockMvc.perform(receipt().header("X-WMS-Receipt-Key", "wrong")).andExpect(status().isForbidden());
        verifyNoInteractions(receipts);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void postedCheckRejectsDifferentReceipt() throws Exception {
        doThrow(new InvalidStateException("receipt.differentData")).when(receipts).isPosted(any());
        mockMvc.perform(receipt("/internal/receipts/posted")).andExpect(status().isConflict());
    }

    @Test
    void lotMismatchHasAStableCode() throws Exception {
        doThrow(new LotExpiryMismatchException("LOT-1", "product-1", Map.of())).when(receipts).receive(any());
        mockMvc.perform(receipt().header("X-WMS-Receipt-Key", KEY))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("LOT_EXPIRY_MISMATCH"));
    }

    private static MockHttpServletRequestBuilder receipt() {
        return receipt("/internal/receipts");
    }

    private static MockHttpServletRequestBuilder receipt(String path) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content("""
                {"orderId": "po-1", "warehouseId": "w-1", "userId": "user-1", "username": "staff",
                 "items": [{"productId": "p-1", "lotNumber": "LOT-1", "quantity": 3}]}
                """);
    }
}
