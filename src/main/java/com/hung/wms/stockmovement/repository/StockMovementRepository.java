package com.hung.wms.stockmovement.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends BaseRepository<StockMovementEntity, String> {
    // The response reads lotNumber / expiryDate of the lot: join it in the page query instead of 1 SELECT per row
    @Override
    @EntityGraph(attributePaths = {"lot"})
    Page<StockMovementEntity> findAll(Specification<StockMovementEntity> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"lot"})
    Optional<StockMovementEntity> findById(String id);
}
