package com.hung.wms.stockmovement.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends BaseRepository<StockMovementEntity, String> {
    Optional<StockMovementEntity> findById(String id);
}
