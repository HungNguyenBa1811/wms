package com.hung.wms.inventory.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.inventory.repository.custom.InventoryRepositoryCustom;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryRepository extends BaseRepository<InventoryEntity, String>,
                                             InventoryRepositoryCustom {
    List<InventoryEntity> findAll();
    Optional<InventoryEntity> findById(String id);
    boolean existsByProduct_IdAndQuantityGreaterThan(String productId, Integer quantity);
    boolean existsByWarehouse_IdAndQuantityGreaterThan(String warehouseId, Integer quantity);

    // Receive: addQuantities (InventoryRepositoryCustom) adds every item of the PO in 1 upsert statement,
    // creating missing rows. Replaces findAllByWarehouseIdAndProductIdInForUpdate + INSERT / UPDATE, which raced
    // when the row did not exist yet (nothing to lock).
}
