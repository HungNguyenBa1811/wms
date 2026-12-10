package com.hung.wms.category.repository;

import com.hung.wms.category.entity.CategoryEntity;
import com.hung.wms.common.repository.SoftDeleteRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRepository extends SoftDeleteRepository<CategoryEntity, String> {
    List<CategoryEntity> findAll();
    Optional<CategoryEntity> findById(String id);
    boolean existsByName(String name);
    boolean existsByNameAndIdNot(String name, String id);
}
