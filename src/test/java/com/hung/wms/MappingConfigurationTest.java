package com.hung.wms;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.product.dto.request.ProductRequest;
import com.hung.wms.product.dto.response.ProductResponse;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.supplier.entity.SupplierEntity;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MappingConfigurationTest {
    @Autowired
    private ModelMapper modelMapper;
    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;

    @Test
    void productMappingLeavesCategoryResolutionToTheServiceAndReturnsItsId() {
        ProductRequest request = new ProductRequest();
        request.setCategoryId("category-1");
        assertThat(modelMapper.map(request, ProductEntity.class).getCategory()).isNull();

        CategoryEntity category = new CategoryEntity();
        category.setId("category-1");
        ProductEntity product = new ProductEntity();
        product.setCategory(category);
        assertThat(modelMapper.map(product, ProductResponse.class).getCategoryId()).isEqualTo("category-1");
    }

    @Test
    void purchaseOrderMappingLeavesRelationsToTheServiceAndPreservesResponseIdsAndItems() {
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId("supplier-1");
        request.setWarehouseId("warehouse-1");
        PurchaseOrderEntity mapped = purchaseOrderMapper.toEntity(request);
        assertThat(mapped.getSupplier()).isNull();
        assertThat(mapped.getWarehouse()).isNull();
        assertThat(mapped.getPurchaseOrderItems()).isEmpty();

        SupplierEntity supplier = new SupplierEntity();
        supplier.setId("supplier-1");
        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setId("warehouse-1");
        ProductEntity product = new ProductEntity();
        product.setId("product-1");
        PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
        item.setProduct(product);
        item.setQuantity(5);
        mapped.setSupplier(supplier);
        mapped.setWarehouse(warehouse);
        mapped.getPurchaseOrderItems().add(item);

        PurchaseOrderResponse response = purchaseOrderMapper.toResponse(mapped);
        assertThat(response.getSupplierId()).isEqualTo("supplier-1");
        assertThat(response.getWarehouseId()).isEqualTo("warehouse-1");
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getProductId()).isEqualTo("product-1");
        assertThat(response.getItems().get(0).getQuantity()).isEqualTo(5);
    }

    @Test
    void inventoryResponsePreservesProductAndWarehouseIds() {
        ProductEntity product = new ProductEntity();
        product.setId("product-1");
        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setId("warehouse-1");
        InventoryEntity inventory = new InventoryEntity();
        inventory.setProduct(product);
        inventory.setWarehouse(warehouse);

        InventoryResponse response = modelMapper.map(inventory, InventoryResponse.class);
        assertThat(response.getProductId()).isEqualTo("product-1");
        assertThat(response.getWarehouseId()).isEqualTo("warehouse-1");
    }

    @Test
    void stockMovementResponsePreservesProductWarehouseAndUserIds() {
        ProductEntity product = new ProductEntity();
        product.setId("product-1");
        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setId("warehouse-1");
        UserEntity user = new UserEntity();
        user.setId("user-1");
        StockMovementEntity movement = new StockMovementEntity();
        movement.setProduct(product);
        movement.setWarehouse(warehouse);
        movement.setPerformedBy(user);

        StockMovementResponse response = modelMapper.map(movement, StockMovementResponse.class);
        assertThat(response.getProductId()).isEqualTo("product-1");
        assertThat(response.getWarehouseId()).isEqualTo("warehouse-1");
        assertThat(response.getPerformedBy()).isEqualTo("user-1");
    }
}
