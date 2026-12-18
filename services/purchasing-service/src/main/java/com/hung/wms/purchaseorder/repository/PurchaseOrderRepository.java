package com.hung.wms.purchaseorder.repository;

import com.hung.wms.common.repository.BaseRepository;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.enums.PurchaseOrderStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.stereotype.Repository;

@Repository
public interface PurchaseOrderRepository extends BaseRepository<PurchaseOrderEntity, String> {
    @Override
    @EntityGraph(attributePaths = {"purchaseOrderItems"})
    Page<PurchaseOrderEntity> findAll(Specification<PurchaseOrderEntity> spec, Pageable pageable);

    List<PurchaseOrderEntity> findAll();
    // GET /purchase-orders/{id}: PO + items in 1 query instead of 2
    @EntityGraph(attributePaths = {"purchaseOrderItems"})
    Optional<PurchaseOrderEntity> findById(String id);
    boolean existsBySupplier_IdAndStatusNot(String supplierId, PurchaseOrderStatus status);
    boolean existsByWarehouseIdAndStatusNot(String warehouseId, PurchaseOrderStatus status);
    boolean existsByPurchaseOrderItems_ProductIdAndStatusNot(String productId, PurchaseOrderStatus status);
}
