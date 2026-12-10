package com.hung.wms.product.service.impl;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.category.service.CategoryLookupService;
import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.common.exception.ResourceInUseException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.product.mapper.ProductMapper;
import com.hung.wms.product.repository.ProductRepository;
import com.hung.wms.purchaseorder.service.PurchaseOrderUsageService;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.Mock;
import org.modelmapper.ModelMapper;
import org.springframework.dao.DataIntegrityViolationException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductServiceImpl")
class ProductServiceImplTest {
    private static final String PRODUCT_ID = "product-1";
    private static final String CATEGORY_ID = "category-1";

    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryLookupService categoryLookupService;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private PurchaseOrderUsageService purchaseOrderUsageService;
    @Mock
    private ProductMapper productMapper;
    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    @Nested
    @DisplayName("createProduct")
    class Create {
        @Test
        @DisplayName("trùng productCode -> ResourceDuplicateException (409), không lưu")
        void duplicateCode() {
            // given
            ProductRequest request = request("P-001", CATEGORY_ID);
            when(productMapper.toEntity(request)).thenReturn(new ProductEntity());
            when(productRepository.existsByProductCode("P-001")).thenReturn(true);

            // when / then
            assertThatThrownBy(() -> productService.createProduct(request))
                    .isInstanceOf(ResourceDuplicateException.class);
            verify(productRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("category không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void categoryNotFound() {
            // given
            ProductRequest request = request("P-001", CATEGORY_ID);
            when(productMapper.toEntity(request)).thenReturn(new ProductEntity());
            when(productRepository.existsByProductCode("P-001")).thenReturn(false);
            when(categoryLookupService.findActiveById(CATEGORY_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> productService.createProduct(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(CATEGORY_ID);
            verify(productRepository, never()).saveAndFlush(any());
        }

        @Test
        @DisplayName("thành công: gán category đã resolve rồi lưu")
        void createsProduct() {
            // given
            ProductRequest request = request("P-001", CATEGORY_ID);
            ProductEntity entity = new ProductEntity();
            CategoryEntity category = category();
            ProductResponse response = new ProductResponse();
            when(productMapper.toEntity(request)).thenReturn(entity);
            when(productRepository.existsByProductCode("P-001")).thenReturn(false);
            when(categoryLookupService.findActiveById(CATEGORY_ID)).thenReturn(Optional.of(category));
            when(productRepository.saveAndFlush(entity)).thenReturn(entity);
            when(productMapper.toResponse(entity)).thenReturn(response);

            // when
            ProductResponse result = productService.createProduct(request);

            // then
            assertThat(entity.getCategory()).isSameAs(category);
            assertThat(result).isSameAs(response);
        }

        @Test
        @DisplayName("request khác vừa tạo cùng productCode (unique key chặn lúc flush) -> ResourceDuplicateException (409)")
        void duplicateCodeCreatedConcurrently() {
            // given: existsByProductCode did not see the other request's row yet
            ProductRequest request = request("P-001", CATEGORY_ID);
            ProductEntity entity = new ProductEntity();
            when(productMapper.toEntity(request)).thenReturn(entity);
            when(productRepository.existsByProductCode("P-001")).thenReturn(false);
            when(categoryLookupService.findActiveById(CATEGORY_ID)).thenReturn(Optional.of(category()));
            when(productRepository.saveAndFlush(entity)).thenThrow(integrityViolation(ConstraintKind.UNIQUE));

            // when / then
            assertThatThrownBy(() -> productService.createProduct(request))
                    .isInstanceOf(ResourceDuplicateException.class);
        }

        @Test
        @DisplayName("lỗi ràng buộc khác unique lúc flush -> ném lại nguyên lỗi, không đổi thành 409")
        void otherIntegrityViolationIsRethrown() {
            // given
            ProductRequest request = request("P-001", CATEGORY_ID);
            ProductEntity entity = new ProductEntity();
            DataIntegrityViolationException violation = integrityViolation(ConstraintKind.FOREIGN_KEY);
            when(productMapper.toEntity(request)).thenReturn(entity);
            when(productRepository.existsByProductCode("P-001")).thenReturn(false);
            when(categoryLookupService.findActiveById(CATEGORY_ID)).thenReturn(Optional.of(category()));
            when(productRepository.saveAndFlush(entity)).thenThrow(violation);

            // when / then
            assertThatThrownBy(() -> productService.createProduct(request)).isSameAs(violation);
        }

        @Test
        @DisplayName("không gửi importedAt -> mặc định hôm nay")
        void importedAtDefaultsToToday() {
            // given
            ProductRequest request = request("P-001", CATEGORY_ID);
            ProductEntity entity = new ProductEntity();
            when(productMapper.toEntity(request)).thenReturn(entity);
            when(productRepository.existsByProductCode("P-001")).thenReturn(false);
            when(categoryLookupService.findActiveById(CATEGORY_ID)).thenReturn(Optional.of(category()));
            when(productRepository.saveAndFlush(entity)).thenReturn(entity);

            // when
            productService.createProduct(request);

            // then
            assertThat(entity.getImportedAt()).isEqualTo(LocalDate.now());
        }

        @Test
        @DisplayName("chỉ gửi expiryDate trong quá khứ (importedAt mặc định hôm nay) -> BadRequestException (400), không lưu")
        void expiryBeforeDefaultImportedAt() {
            // given
            ProductRequest request = request("P-001", CATEGORY_ID);
            ProductEntity entity = new ProductEntity();
            entity.setExpiryDate(LocalDate.now().minusDays(1));
            when(productMapper.toEntity(request)).thenReturn(entity);
            when(productRepository.existsByProductCode("P-001")).thenReturn(false);
            when(categoryLookupService.findActiveById(CATEGORY_ID)).thenReturn(Optional.of(category()));

            // when / then
            assertThatThrownBy(() -> productService.createProduct(request))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessage("Expiry date must not be before imported date");
            verify(productRepository, never()).saveAndFlush(any());
        }
    }

    @Nested
    @DisplayName("updateProduct")
    class Update {
        @Test
        @DisplayName("PUT chỉ gửi expiryDate, trước importedAt đang lưu -> BadRequestException (400)")
        void expiryBeforeStoredImportedAt() {
            // given: modelMapper is a mock, so the entity already holds the merged values
            ProductEntity entity = product();
            entity.setImportedAt(LocalDate.of(2026, 1, 10));
            entity.setExpiryDate(LocalDate.of(2026, 1, 1));
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.of(entity));
            when(productRepository.existsByProductCodeAndIdNot(null, PRODUCT_ID)).thenReturn(false);

            // when / then
            assertThatThrownBy(() -> productService.updateProduct(PRODUCT_ID, new ProductRequest()))
                    .isInstanceOf(BadRequestException.class);
        }

        @Test
        @DisplayName("không tồn tại hoặc đã xóa mềm -> ResourceNotFoundException (404)")
        void notFound() {
            // given
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> productService.updateProduct(PRODUCT_ID, request("P-001", null)))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("đổi sang productCode của product khác -> ResourceDuplicateException (409)")
        void duplicateCode() {
            // given
            ProductEntity entity = product();
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.of(entity));
            when(productRepository.existsByProductCodeAndIdNot("P-002", PRODUCT_ID)).thenReturn(true);

            // when / then
            assertThatThrownBy(() -> productService.updateProduct(PRODUCT_ID, request("P-002", null)))
                    .isInstanceOf(ResourceDuplicateException.class);
            verify(modelMapper, never()).map(any(), any());
        }

        @Test
        @DisplayName("không gửi categoryId -> giữ category cũ")
        void keepsCategoryWhenNotSent() {
            // given
            ProductEntity entity = product();
            CategoryEntity oldCategory = entity.getCategory();
            ProductRequest request = request(null, null);
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.of(entity));
            when(productRepository.existsByProductCodeAndIdNot(null, PRODUCT_ID)).thenReturn(false);

            // when
            productService.updateProduct(PRODUCT_ID, request);

            // then
            verify(modelMapper).map(request, entity);
            assertThat(entity.getCategory()).isSameAs(oldCategory);
        }
    }

    @Test
    @DisplayName("findProductById: không tồn tại -> ResourceNotFoundException (404)")
    void findByIdNotFound() {
        // given
        when(productRepository.findByIdAndIsDeletedFalse(PRODUCT_ID)).thenReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> productService.findProductById(PRODUCT_ID))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(PRODUCT_ID);
    }

    @Nested
    @DisplayName("deleteProductById")
    class Delete {
        @Test
        @DisplayName("không tồn tại hoặc đã xóa -> ResourceNotFoundException (404)")
        void notFound() {
            // given
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.empty());

            // when / then
            assertThatThrownBy(() -> productService.deleteProductById(PRODUCT_ID))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("còn tồn kho > 0 -> ResourceInUseException (409), không xóa")
        void stillHasStock() {
            // given
            ProductEntity entity = product();
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.of(entity));
            when(inventoryService.hasStockForProduct(PRODUCT_ID)).thenReturn(true);

            // when / then
            assertThatThrownBy(() -> productService.deleteProductById(PRODUCT_ID))
                    .isInstanceOf(ResourceInUseException.class)
                    .hasMessageContaining("stock");
            assertThat(entity.getIsDeleted()).isFalse();
            verify(productRepository, never()).save(any());
        }

        @Test
        @DisplayName("nằm trong PO PENDING -> ResourceInUseException (409), không xóa")
        void inPendingPurchaseOrder() {
            // given
            ProductEntity entity = product();
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.of(entity));
            when(inventoryService.hasStockForProduct(PRODUCT_ID)).thenReturn(false);
            when(purchaseOrderUsageService.hasPendingOrdersForProduct(PRODUCT_ID))
                    .thenReturn(true);

            // when / then
            assertThatThrownBy(() -> productService.deleteProductById(PRODUCT_ID))
                    .isInstanceOf(ResourceInUseException.class)
                    .hasMessageContaining("pending purchase order");
            assertThat(entity.getIsDeleted()).isFalse();
            verify(productRepository, never()).save(any());
        }

        @Test
        @DisplayName("không còn được dùng -> xóa mềm (isDeleted = true)")
        void softDeletes() {
            // given
            ProductEntity entity = product();
            when(productRepository.findByIdAndIsDeletedFalseForUpdate(PRODUCT_ID)).thenReturn(Optional.of(entity));
            when(inventoryService.hasStockForProduct(PRODUCT_ID)).thenReturn(false);
            when(purchaseOrderUsageService.hasPendingOrdersForProduct(PRODUCT_ID))
                    .thenReturn(false);

            // when
            productService.deleteProductById(PRODUCT_ID);

            // then
            assertThat(entity.getIsDeleted()).isTrue();
            verify(productRepository).save(entity);
            verify(productRepository, never()).delete(any(ProductEntity.class));
            verify(productRepository, never()).deleteById(any());
        }
    }

    private static ProductRequest request(String productCode, String categoryId) {
        ProductRequest request = new ProductRequest();
        request.setProductCode(productCode);
        request.setName("Mouse");
        request.setPrice(new BigDecimal("10.00"));
        request.setCategoryId(categoryId);
        return request;
    }

    private static CategoryEntity category() {
        CategoryEntity category = new CategoryEntity();
        category.setId(CATEGORY_ID);
        category.setName("Electronics");
        return category;
    }

    private static ProductEntity product() {
        ProductEntity product = new ProductEntity();
        product.setId(PRODUCT_ID);
        product.setProductCode("P-001");
        product.setCategory(category());
        return product;
    }

    // What Spring throws when a flush hits a database constraint: Hibernate's exception wrapped as the cause
    private static DataIntegrityViolationException integrityViolation(ConstraintKind kind) {
        ConstraintViolationException cause = new ConstraintViolationException(
                "constraint violated", new SQLException("constraint violated"), kind, "some_constraint");
        return new DataIntegrityViolationException("could not execute statement", cause);
    }
}
