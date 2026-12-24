package com.hung.wms.purchaseorder.repository;

import com.hung.wms.purchaseorder.entity.OrderReferenceEntity;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderReferenceRepository extends JpaRepository<OrderReferenceEntity, String> {
    boolean existsByReferenceAndExpiresAtAfter(String reference, LocalDateTime now);

    @Modifying
    @Query("DELETE FROM OrderReferenceEntity r WHERE r.expiresAt < :now")
    void deleteExpired(@Param("now") LocalDateTime now);
}
