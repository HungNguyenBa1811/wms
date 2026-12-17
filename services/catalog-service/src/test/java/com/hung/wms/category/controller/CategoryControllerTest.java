package com.hung.wms.category.controller;

import com.hung.wms.category.dto.request.CategoryRequest;
import com.hung.wms.category.service.CategoryService;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.web.ControllerSliceTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CategoryController.class)
@WithMockUser(roles = "ADMIN")
@DisplayName("Category controller (@WebMvcTest)")
class CategoryControllerTest extends ControllerSliceTestSupport {
    @MockitoBean
    private CategoryService categoryService;

    @Test
    @DisplayName("POST /api/categories trùng name -> 409")
    void createDuplicateCategory() throws Exception {
        // given
        when(categoryService.createCategory(any(CategoryRequest.class)))
                .thenThrow(new ResourceDuplicateException("Category name already exists"));

        // when / then
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Electronics\"}"))
                .andExpect(errorResponse(409, "Conflict", "Category name already exists", "/api/categories"));
    }

    @Test
    @DisplayName("POST /api/categories thiếu name -> 400")
    void createCategoryWithoutName() throws Exception {
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(errorResponse(400, "Bad Request", "Validation failed", "/api/categories"))
                .andExpect(jsonPath("$.detail[0]").value("name: Name is required"));
        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("DELETE /api/categories/{id} còn product -> 409")
    void deleteCategoryInUse() throws Exception {
        // given
        doThrow(new ResourceInUseException("Cannot delete category c-1: it still has products"))
                .when(categoryService).deleteCategoryById("c-1");

        // when / then
        mockMvc.perform(delete("/api/categories/c-1"))
                .andExpect(errorResponse(409, "Conflict", "Cannot delete category c-1: it still has products", "/api/categories/c-1"));
    }

    @Test
    @DisplayName("DELETE /api/categories/{id} -> 204")
    void deleteCategory() throws Exception {
        mockMvc.perform(delete("/api/categories/c-1"))
                .andExpect(status().isNoContent());
        verify(categoryService).deleteCategoryById("c-1");
    }

    @Test
    @WithMockUser(roles = "STAFF")
    void staffCannotDeleteCategory() throws Exception {
        mockMvc.perform(delete("/api/categories/c-1")).andExpect(status().isForbidden());
        verifyNoInteractions(categoryService);
    }
}
