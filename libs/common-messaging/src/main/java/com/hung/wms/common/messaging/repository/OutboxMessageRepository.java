package com.hung.wms.common.messaging.repository;

import com.hung.wms.common.messaging.entity.OutboxMessageEntity;
import com.hung.wms.common.repository.BaseRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxMessageRepository extends BaseRepository<OutboxMessageEntity, String> {
    @Query("SELECT m.id FROM OutboxMessageEntity m WHERE m.sentAt IS NULL AND m.nextAttemptAt <= :now ORDER BY m.nextAttemptAt")
    List<String> findDueIds(@Param("now") LocalDateTime now, Limit limit);

    @Modifying
    @Query("DELETE FROM OutboxMessageEntity m WHERE m.sentAt < :before")
    void deleteSentBefore(@Param("before") LocalDateTime before);
}
