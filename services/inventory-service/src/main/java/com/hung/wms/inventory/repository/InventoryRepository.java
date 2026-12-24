package com.hung.wms.inventory.repository;

import com.hung.wms.inventory.entity.InventoryEntity;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

public interface InventoryRepository extends Repository<InventoryEntity, String>,
                                             JpaSpecificationExecutor<InventoryEntity> {
}
