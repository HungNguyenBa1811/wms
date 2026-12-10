package com.hung.wms.supplier.repository;

import com.hung.wms.common.repository.SoftDeleteRepository;
import com.hung.wms.supplier.entity.SupplierEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplierRepository extends SoftDeleteRepository<SupplierEntity, String> {
    List<SupplierEntity> findAll();
    Optional<SupplierEntity> findById(String id);
    void deleteById(String id);
    boolean existsById(String id);
}
