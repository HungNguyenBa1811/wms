package com.hung.wms.stockmovement.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.stockmovement.dto.internal.InboundTotal;
import com.hung.wms.stockmovement.dto.response.InboundSummaryResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Limit;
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
            SELECT new com.hung.wms.stockmovement.dto.internal.InboundTotal(
                m.warehouse.id, m.productId, SUM(m.quantity), COUNT(m))
            FROM StockMovementEntity m
            WHERE m.movementType = :type AND m.createdAt >= :from AND m.createdAt < :to
            GROUP BY m.warehouse.id, m.productId
            """)
    List<InboundTotal> sumByType(@Param("type") MovementType type, @Param("from") LocalDateTime from,
                                 @Param("to") LocalDateTime to);

    @Query("""
            SELECT new com.hung.wms.stockmovement.dto.response.InboundSummaryResponse(
                CAST(m.createdAt AS LocalDate), SUM(m.quantity), COUNT(m))
            FROM StockMovementEntity m
            WHERE m.movementType = com.hung.wms.stockmovement.enums.MovementType.IN
              AND m.createdAt >= :from AND m.createdAt < :to
              AND (:warehouseId IS NULL OR m.warehouse.id = :warehouseId)
              AND (:productId IS NULL OR m.productId = :productId)
            GROUP BY CAST(m.createdAt AS LocalDate)
            ORDER BY CAST(m.createdAt AS LocalDate)
            """)
    List<InboundSummaryResponse> sumInboundByDay(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                                @Param("warehouseId") String warehouseId,
                                                @Param("productId") String productId);

    @Query("""
            SELECT new com.hung.wms.stockmovement.dto.response.InboundSummaryResponse(
                m.warehouse.id, SUM(m.quantity), COUNT(m))
            FROM StockMovementEntity m
            WHERE m.movementType = com.hung.wms.stockmovement.enums.MovementType.IN
              AND m.createdAt >= :from AND m.createdAt < :to
              AND (:warehouseId IS NULL OR m.warehouse.id = :warehouseId)
              AND (:productId IS NULL OR m.productId = :productId)
            GROUP BY m.warehouse.id
            ORDER BY SUM(m.quantity) DESC, m.warehouse.id
            """)
    List<InboundSummaryResponse> sumInboundByWarehouse(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                                      @Param("warehouseId") String warehouseId,
                                                      @Param("productId") String productId, Limit limit);

    @Query("""
            SELECT new com.hung.wms.stockmovement.dto.response.InboundSummaryResponse(
                m.productId, SUM(m.quantity), COUNT(m))
            FROM StockMovementEntity m
            WHERE m.movementType = com.hung.wms.stockmovement.enums.MovementType.IN
              AND m.createdAt >= :from AND m.createdAt < :to
              AND (:warehouseId IS NULL OR m.warehouse.id = :warehouseId)
              AND (:productId IS NULL OR m.productId = :productId)
            GROUP BY m.productId
            ORDER BY SUM(m.quantity) DESC, m.productId
            """)
    List<InboundSummaryResponse> sumInboundByProduct(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                                    @Param("warehouseId") String warehouseId,
                                                    @Param("productId") String productId, Limit limit);
}
