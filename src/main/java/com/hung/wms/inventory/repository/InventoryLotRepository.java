package com.hung.wms.inventory.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.repository.custom.InventoryLotRepositoryCustom;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryLotRepository extends BaseRepository<InventoryLotEntity, String>,
                                                InventoryLotRepositoryCustom {
    @Override
    Page<InventoryLotEntity> findAll(Specification<InventoryLotEntity> spec, Pageable pageable);

    // Receive, right after the upsert: reads the lots it just created / increased. FOR UPDATE = current read of the
    // latest committed values (the upsert already holds these row locks, so it does not wait). The caller keeps
    // only the exact (productId, lotNumber) pairs it received
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM InventoryLotEntity l WHERE l.warehouse.id = :warehouseId "
            + "AND l.product.id IN :productIds AND l.lotNumber IN :lotNumbers")
    List<InventoryLotEntity> findAllForReceiveForUpdate(@Param("warehouseId") String warehouseId,
                                                        @Param("productIds") Collection<String> productIds,
                                                        @Param("lotNumbers") Collection<String> lotNumbers);
}
