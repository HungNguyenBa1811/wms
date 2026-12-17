package com.hung.wms.product.repository;

import com.hung.wms.common.repository.SoftDeleteRepository;
import com.hung.wms.product.entity.ProductEntity;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends SoftDeleteRepository<ProductEntity, String> {
    List<ProductEntity> findAll();
    Optional<ProductEntity> findById(String id);
    void deleteById(String id);
    boolean existsById(String id);
    boolean existsByProductCode(String productCode);
    boolean existsByProductCodeAndIdNot(String productCode, String id);
    boolean existsByCategory_IdAndIsDeletedFalse(String categoryId);

    // Wait for a concurrent delete to commit before answering a PO validation request.
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT p FROM ProductEntity p WHERE p.id IN :ids AND p.isDeleted = false ORDER BY p.id")
    List<ProductEntity> findAllByIdInAndIsDeletedFalseForShare(@Param("ids") Collection<String> ids);
}
