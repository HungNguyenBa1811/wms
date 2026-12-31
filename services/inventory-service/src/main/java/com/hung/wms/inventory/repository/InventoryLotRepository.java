package com.hung.wms.inventory.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.inventory.dto.internal.ExpiryTotal;
import com.hung.wms.inventory.dto.response.StockSummaryResponse;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.repository.custom.InventoryLotRepositoryCustom;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryLotRepository extends BaseRepository<InventoryLotEntity, String>,
                                                InventoryLotRepositoryCustom {
    @Override
    Page<InventoryLotEntity> findAll(Specification<InventoryLotEntity> spec, Pageable pageable);

    boolean existsByProductIdAndQuantityGreaterThan(String productId, Integer quantity);
    boolean existsByWarehouse_IdAndQuantityGreaterThan(String warehouseId, Integer quantity);

    // No FOR UPDATE: the upsert holds these locks, and the two IN lists also match other lots
    @Query("SELECT l FROM InventoryLotEntity l WHERE l.warehouse.id = :warehouseId "
            + "AND l.productId IN :productIds AND l.lotNumber IN :lotNumbers")
    List<InventoryLotEntity> findAllForReceive(@Param("warehouseId") String warehouseId,
                                               @Param("productIds") Collection<String> productIds,
                                               @Param("lotNumbers") Collection<String> lotNumbers);

    @Query("""
            SELECT new com.hung.wms.inventory.dto.response.StockSummaryResponse(
                l.warehouse.id, SUM(l.quantity), COUNT(DISTINCT l.productId), COUNT(l))
            FROM InventoryLotEntity l
            WHERE l.quantity > 0 AND (:productId IS NULL OR l.productId = :productId)
            GROUP BY l.warehouse.id
            ORDER BY SUM(l.quantity) DESC, l.warehouse.id
            """)
    List<StockSummaryResponse> sumByWarehouse(@Param("productId") String productId);

    @Query("""
            SELECT new com.hung.wms.inventory.dto.internal.ExpiryTotal(l.expiryDate, SUM(l.quantity), COUNT(l))
            FROM InventoryLotEntity l
            WHERE l.quantity > 0 AND (:warehouseId IS NULL OR l.warehouse.id = :warehouseId)
            GROUP BY l.expiryDate
            """)
    List<ExpiryTotal> sumByExpiryDate(@Param("warehouseId") String warehouseId);
}
