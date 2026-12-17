package com.hung.wms.warehouse.controller;

import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.common.web.ControllerSliceTestSupport;
import com.hung.wms.warehouse.controller.WarehouseController;
import com.hung.wms.warehouse.dto.request.WarehouseRequest;
import com.hung.wms.warehouse.service.WarehouseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WarehouseController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("Warehouse controller (@WebMvcTest)")
class WarehouseControllerTest extends ControllerSliceTestSupport {
    @MockitoBean
    private WarehouseService warehouseService;

    // ---------- Warehouse ----------

    @Test
    @DisplayName("POST /api/warehouses thiếu field bắt buộc -> 400")
    void createWarehouseMissingFields() throws Exception {
        mockMvc.perform(post("/api/warehouses").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Main\"}"))
                .andExpect(errorResponse(400, "Bad Request", "Validation failed", "/api/warehouses"))
                .andExpect(jsonPath("$.detail", containsInAnyOrder(
                        "warehouseCode: Warehouse code is required",
                        "location: Location is required")));
        verifyNoInteractions(warehouseService);
    }

    @Test
    @DisplayName("PUT /api/warehouses/{id} đổi sang mã đã có -> 409")
    void updateWarehouseDuplicateCode() throws Exception {
        // given
        when(warehouseService.updateWarehouse(eq("w-1"), any(WarehouseRequest.class)))
                .thenThrow(new ResourceDuplicateException("Warehouse code already exists"));

        // when / then
        mockMvc.perform(put("/api/warehouses/w-1").contentType(MediaType.APPLICATION_JSON).content("{\"warehouseCode\": \"WH-002\"}"))
                .andExpect(errorResponse(409, "Conflict", "Warehouse code already exists", "/api/warehouses/w-1"));
    }

    @Test
    @DisplayName("GET /api/warehouses/{id} không tồn tại -> 404")
    void getWarehouseNotFound() throws Exception {
        // given
        when(warehouseService.findWarehouseById("missing"))
                .thenThrow(new ResourceNotFoundException("Warehouse not found with id: missing"));

        // when / then
        mockMvc.perform(get("/api/warehouses/missing"))
                .andExpect(errorResponse(404, "Not Found", "Warehouse not found with id: missing", "/api/warehouses/missing"));
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staffCannotEditWarehouse() throws Exception {
        mockMvc.perform(put("/api/warehouses/w-1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to access this resource"));
        verifyNoInteractions(warehouseService);
    }
}
