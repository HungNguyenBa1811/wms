package com.hung.wms.common.repository;

import com.hung.wms.common.entity.CreateRequestEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CreateRequestRepository extends BaseRepository<CreateRequestEntity, String> {
    // A concurrent duplicate waits here. If the first one rolls back, the key is free again
    @Modifying
    @Query(value = """
            INSERT INTO create_requests (id, payload) VALUES (:id, :payload)
            ON DUPLICATE KEY UPDATE id = id
            """, nativeQuery = true)
    void claim(@Param("id") String id, @Param("payload") String payload);
}
