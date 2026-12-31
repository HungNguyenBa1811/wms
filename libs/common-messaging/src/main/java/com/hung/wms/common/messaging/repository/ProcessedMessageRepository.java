package com.hung.wms.common.messaging.repository;

import com.hung.wms.common.messaging.entity.ProcessedMessageEntity;
import com.hung.wms.common.repository.BaseRepository;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProcessedMessageRepository extends BaseRepository<ProcessedMessageEntity, ProcessedMessageEntity.Key> {
    // Returns 0 for a repeated message. A concurrent duplicate waits here until the first one commits or rolls back
    @Modifying
    @Query(value = "INSERT IGNORE INTO processed_messages (message_id, queue, processed_at) VALUES (:messageId, :queue, :now)",
            nativeQuery = true)
    int claim(@Param("messageId") String messageId, @Param("queue") String queue, @Param("now") LocalDateTime now);

    @Modifying
    @Query("DELETE FROM ProcessedMessageEntity m WHERE m.processedAt < :before")
    void deleteProcessedBefore(@Param("before") LocalDateTime before);
}
