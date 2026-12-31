package com.hung.wms.concurrency;

import com.hung.wms.category.dto.request.CategoryRequest;
import com.hung.wms.category.service.CategoryService;
import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.product.client.ProductUsageClient;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.enums.ProductUsage;
import com.hung.wms.product.service.ProductLookupService;
import com.hung.wms.product.service.ProductService;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@Tag("mysql")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/${wms.test.schema:wms}_catalog_test?createDatabaseIfNotExist=true",
        "spring.profiles.active=uat,seed",
        "spring.jpa.show-sql=false",
        "eureka.client.enabled=false"
})
class ProductConcurrencyTest {
    @Autowired private ProductService products;
    @Autowired private ProductLookupService lookup;
    @Autowired private CategoryService categories;
    @Autowired private TransactionTemplate transaction;
    @MockitoBean private ProductUsageClient usage;

    @Test
    void createProductWithSameCode_loserGetsDuplicate() {
        ProductRequest request = productRequest();
        var second = transaction.execute(status -> {
            products.createProduct(request);
            var competing = CompletableFuture.runAsync(() -> products.createProduct(request));
            assertThatThrownBy(() -> competing.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return competing;
        });
        assertThatThrownBy(() -> second.get(10, TimeUnit.SECONDS)).hasCauseInstanceOf(ResourceDuplicateException.class);
    }

    @Test
    void renameProductsToSameCode_loserGetsDuplicate() {
        String firstId = products.createProduct(productRequest()).getId();
        String secondId = products.createProduct(productRequest()).getId();
        ProductRequest request = productRequest();
        var second = transaction.execute(status -> {
            products.updateProduct(firstId, request);
            var competing = CompletableFuture.runAsync(() -> products.updateProduct(secondId, request));
            assertThatThrownBy(() -> competing.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return competing;
        });
        assertThatThrownBy(() -> second.get(10, TimeUnit.SECONDS)).hasCauseInstanceOf(ResourceDuplicateException.class);
    }

    @Test
    void createCategoryWithSameName_loserGetsDuplicate() {
        CategoryRequest request = new CategoryRequest();
        request.setName("DUP-" + UUID.randomUUID());
        var second = transaction.execute(status -> {
            categories.createCategory(request);
            var competing = CompletableFuture.runAsync(() -> categories.createCategory(request));
            assertThatThrownBy(() -> competing.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return competing;
        });
        assertThatThrownBy(() -> second.get(10, TimeUnit.SECONDS)).hasCauseInstanceOf(ResourceDuplicateException.class);
    }

    @Test
    void orderValidationWaitsForUncommittedDeletionThenExcludesProduct() throws Exception {
        String id = products.createProduct(productRequest()).getId();
        when(usage.usage(id)).thenReturn(ProductUsage.UNUSED);
        var validation = transaction.execute(status -> {
            products.deleteProductById(id);
            var competing = CompletableFuture.supplyAsync(() -> lookup.activeIds(Set.of(id)));
            assertThatThrownBy(() -> competing.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
            return competing;
        });
        assertThat(validation.get(10, TimeUnit.SECONDS)).isEmpty();
    }

    private ProductRequest productRequest() {
        ProductRequest request = new ProductRequest();
        request.setProductCode("DUP-" + UUID.randomUUID().toString().substring(0, 8));
        request.setName("Concurrency test");
        request.setCategoryId("11111111-1111-1111-1111-111111111111");
        request.setPrice(BigDecimal.TEN);
        return request;
    }
}
