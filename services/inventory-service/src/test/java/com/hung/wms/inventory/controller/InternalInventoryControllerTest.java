package com.hung.wms.inventory.controller;

import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import java.util.List;
import java.util.Optional;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import com.hung.wms.common.web.ControllerSliceTestSupport;
import com.hung.wms.inventory.service.InboundReceiptService;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternalInventoryController.class)
class InternalInventoryControllerTest extends ControllerSliceTestSupport {
    @MockitoBean
    private InventoryService inventory;
    @MockitoBean
    private InboundReceiptService receipts;
    @MockitoBean
    private WarehouseLookupService warehouses;

    @Test
    void staffCannotReadInternalReceipts() throws Exception {
        mockMvc.perform(get("/internal/receipts/po-1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/receipts/po-1").with(user("staff").roles("WAREHOUSE_STAFF"))).andExpect(status().isForbidden());
        verifyNoInteractions(receipts);
    }

    @Test
    @WithMockUser(roles = "MANAGER")
    void returnsThePostedReceipt() throws Exception {
        when(receipts.findByOrderId("po-1")).thenReturn(Optional.of(new InboundReceipt("po-1", "w-1", "user-1", "staff",
                List.of(new LotReceipt("p-1", "LOT-1", null, 3)))));
        mockMvc.perform(get("/internal/receipts/po-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("po-1"))
                .andExpect(jsonPath("$.items[0].lotNumber").value("LOT-1"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void missingReceiptIsNotFound() throws Exception {
        mockMvc.perform(get("/internal/receipts/po-1")).andExpect(status().isNotFound());
    }
}
