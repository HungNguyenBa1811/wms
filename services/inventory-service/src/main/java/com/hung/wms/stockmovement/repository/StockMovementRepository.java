package com.hung.wms.stockmovement.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import com.hung.wms.stockmovement.service.InboundTotal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface StockMovementRepository extends BaseRepository<StockMovementEntity, String> {
    @Override
    @EntityGraph(attributePaths = {"lot"})
    Page<StockMovementEntity> findAll(Specification<StockMovementEntity> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"lot"})
    Optional<StockMovementEntity> findById(String id);

    @Query("""
            SELECT new com.hung.wms.stockmovement.service.InboundTotal(
                m.warehouse.id, m.productId, SUM(m.quantity), COUNT(m))
            FROM StockMovementEntity m
            WHERE m.movementType = :type AND m.createdAt >= :from AND m.createdAt < :to
            GROUP BY m.warehouse.id, m.productId
            """)
    List<InboundTotal> sumByType(@Param("type") MovementType type, @Param("from") LocalDateTime from,
                                 @Param("to") LocalDateTime to);
}
