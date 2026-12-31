package com.hung.wms.stockmovement.service.impl;

import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import com.hung.wms.stockmovement.mapper.StockMovementMapper;
import com.hung.wms.stockmovement.repository.StockMovementRepository;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import java.util.List;
import java.util.Map;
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
        String product = "product-1";
        WarehouseEntity warehouse = new WarehouseEntity();
        InventoryLotEntity lot = new InventoryLotEntity();
        String userId = "user-1";

        lot.setProductId(product);
        lot.setWarehouse(warehouse);
        lot.setQuantity(25); // Includes previous receipts. Only the incoming five belong in this movement.
        var line = new LotReceipt(product, "LOT-1", null, 5);
        var receipt = new InboundReceipt("po-1", "wh-1", userId, "staff", List.of(line));
        stockMovementService.recordInboundMovements(receipt, Map.of(product, lot));

        ArgumentCaptor<StockMovementEntity> movement = ArgumentCaptor.forClass(StockMovementEntity.class);
        verify(stockMovementRepository).save(movement.capture());
        StockMovementEntity saved = movement.getValue();
        assertThat(saved.getProductId()).isEqualTo(product);
        assertThat(saved.getWarehouse()).isSameAs(warehouse);
        assertThat(saved.getLot()).isSameAs(lot);
        assertThat(saved.getPerformedBy()).isEqualTo(userId);
        assertThat(saved.getMovementType()).isEqualTo(MovementType.IN);
        assertThat(saved.getQuantity()).isEqualTo(5);
        assertThat(saved.getReason()).isEqualTo("Receive purchase order po-1");
    }
}
