package com.hung.wms.warehouse.repository;

import com.hung.wms.common.repository.SoftDeleteRepository;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface WarehouseRepository extends SoftDeleteRepository<WarehouseEntity, String> {
    List<WarehouseEntity> findAll();
    Optional<WarehouseEntity> findById(String id);
    void deleteById(String id);
    boolean existsById(String id);
    boolean existsByWarehouseCodeAndIdNot(String warehouseCode, String id);
    boolean existsByWarehouseCode(String warehouseCode);
}
