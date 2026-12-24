package com.hung.wms.common.repository;

import com.hung.wms.common.entity.SoftDeleteEntity;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;

@NoRepositoryBean
public interface SoftDeleteRepository<T extends SoftDeleteEntity, ID> extends BaseRepository<T, ID> {
    Optional<T> findByIdAndIsDeletedFalse(ID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM #{#entityName} e WHERE e.id = :id AND e.isDeleted = false")
    Optional<T> findByIdAndIsDeletedFalseForUpdate(@Param("id") ID id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT e FROM #{#entityName} e WHERE e.id = :id AND e.isDeleted = false")
    Optional<T> findByIdAndIsDeletedFalseForShare(@Param("id") ID id);
}
