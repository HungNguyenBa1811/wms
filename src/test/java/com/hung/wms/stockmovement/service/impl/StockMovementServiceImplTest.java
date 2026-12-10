package com.hung.wms.stockmovement.service.impl;

import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.product.entity.ProductEntity;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import com.hung.wms.stockmovement.mapper.StockMovementMapper;
import com.hung.wms.stockmovement.repository.StockMovementRepository;
import com.hung.wms.user.entity.UserEntity;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class StockMovementServiceImplTest {
    @Mock
    private StockMovementRepository stockMovementRepository;
    @Spy
    private StockMovementMapper stockMovementMapper = new StockMovementMapper();
    @InjectMocks
    private StockMovementServiceImpl stockMovementService;

    @Test
    void recordsInboundMovementWithTheOriginalProductWarehouseLotAndUser() {
        ProductEntity product = new ProductEntity();
        WarehouseEntity warehouse = new WarehouseEntity();
        InventoryLotEntity lot = new InventoryLotEntity();
        UserEntity user = new UserEntity();

        stockMovementService.recordInboundMovement(product, warehouse, lot, user, 5, "Receive purchase order po-1");

        ArgumentCaptor<StockMovementEntity> movement = ArgumentCaptor.forClass(StockMovementEntity.class);
        verify(stockMovementRepository).save(movement.capture());
        StockMovementEntity saved = movement.getValue();
        assertThat(saved.getProduct()).isSameAs(product);
        assertThat(saved.getWarehouse()).isSameAs(warehouse);
        assertThat(saved.getLot()).isSameAs(lot);
        assertThat(saved.getPerformedBy()).isSameAs(user);
        assertThat(saved.getMovementType()).isEqualTo(MovementType.IN);
        assertThat(saved.getQuantity()).isEqualTo(5);
        assertThat(saved.getReason()).isEqualTo("Receive purchase order po-1");
    }
}
