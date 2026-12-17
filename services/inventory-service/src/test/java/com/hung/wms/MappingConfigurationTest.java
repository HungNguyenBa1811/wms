package com.hung.wms;

import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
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

    @Test
    void inventoryResponsePreservesProductAndWarehouseIds() {
        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setId("warehouse-1");
        InventoryEntity inventory = new InventoryEntity();
        inventory.setProductId("product-1");
        inventory.setWarehouse(warehouse);

        InventoryResponse response = modelMapper.map(inventory, InventoryResponse.class);
        assertThat(response.getProductId()).isEqualTo("product-1");
        assertThat(response.getWarehouseId()).isEqualTo("warehouse-1");
    }

    @Test
    void stockMovementResponsePreservesProductWarehouseAndUserIds() {
        WarehouseEntity warehouse = new WarehouseEntity();
        warehouse.setId("warehouse-1");
        StockMovementEntity movement = new StockMovementEntity();
        movement.setProductId("product-1");
        movement.setWarehouse(warehouse);
        movement.setPerformedBy("user-1");

        StockMovementResponse response = modelMapper.map(movement, StockMovementResponse.class);
        assertThat(response.getProductId()).isEqualTo("product-1");
        assertThat(response.getWarehouseId()).isEqualTo("warehouse-1");
        assertThat(response.getPerformedBy()).isEqualTo("user-1");
    }
}
