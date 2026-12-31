package com.hung.wms.supplier.controller;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.web.ControllerSliceTestSupport;
import com.hung.wms.supplier.controller.SupplierController;
import com.hung.wms.supplier.dto.response.SupplierResponse;
import com.hung.wms.supplier.service.SupplierService;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SupplierController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("Supplier controller (@WebMvcTest)")
class SupplierControllerTest extends ControllerSliceTestSupport {
    @MockitoBean
    private SupplierService supplierService;

    // ---------- Supplier ----------

    @Test
    @DisplayName("GET /api/suppliers -> 200, sort mặc định createdAt DESC")
    void listSuppliers() throws Exception {
        // given
        SupplierResponse supplier = new SupplierResponse();
        supplier.setName("ACME");
        when(supplierService.findAllSuppliers(any(), any()))
                .thenReturn(new PageResponse<>(new PageImpl<>(List.of(supplier), PageRequest.of(0, 20), 1)));

        // when / then
        mockMvc.perform(get("/api/suppliers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("ACME"));
        verify(supplierService).findAllSuppliers(any(), eq(PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "createdAt"))));
    }

    @Test
    @WithMockUser(roles = "PURCHASING_STAFF")
    @DisplayName("POST /api/suppliers email / phone sai -> 400")
    void createSupplierInvalidContact() throws Exception {
        mockMvc.perform(post("/api/suppliers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"ACME\", \"email\": \"not-an-email\", \"phone\": \"12\"}"))
                .andExpect(errorResponse(400, "Validation failed", "/api/suppliers"))
                .andExpect(jsonPath("$.detail", containsInAnyOrder(
                        "email: Email is invalid",
                        "phone: Phone must be 8-15 digits, optionally starting with +")));
        verifyNoInteractions(supplierService);
    }

    @Test
    @DisplayName("DELETE /api/suppliers/{id} có PO PENDING -> 409")
    void deleteSupplierInUse() throws Exception {
        // given
        doThrow(new ResourceInUseException("supplier.inPendingOrder", "s-1"))
                .when(supplierService).deleteSupplierById("s-1");

        // when / then
        mockMvc.perform(delete("/api/suppliers/s-1"))
                .andExpect(errorResponse(409, "Cannot delete supplier s-1: it has a pending purchase order",
                        "/api/suppliers/s-1"));
    }

    @Test
    @WithMockUser(roles = "PURCHASING_STAFF")
    void purchasingCannotDeleteSuppliers() throws Exception {
        mockMvc.perform(delete("/api/suppliers/s-1")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "WAREHOUSE_STAFF")
    @DisplayName("WAREHOUSE_STAFF đọc dữ liệu nền -> 200, ghi -> 403")
    void staffReadsButCannotWrite() throws Exception {
        // given
        when(supplierService.findAllSuppliers(any(), any()))
                .thenReturn(new PageResponse<>(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0)));

        // when / then
        mockMvc.perform(get("/api/suppliers")).andExpect(status().isOk());
        mockMvc.perform(delete("/api/suppliers/s-1")).andExpect(status().isForbidden());
        verify(supplierService, org.mockito.Mockito.never()).deleteSupplierById(any());
    }
}
