package com.hung.wms.common.messaging.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** The inbox: one row for each message that a queue has finished. */
@Getter
@NoArgsConstructor
@Entity
@IdClass(ProcessedMessageEntity.Key.class)
@Table(name = "processed_messages", indexes = @Index(name = "idx_processed_at", columnList = "processed_at"))
public class ProcessedMessageEntity {
    @Id
    @Column(name = "message_id", length = 36)
    private String messageId;

    @Id
    @Column(name = "queue", length = 100)
    private String queue;

    @Column(name = "processed_at", nullable = false)
    private LocalDateTime processedAt;

    public record Key(String messageId, String queue) implements Serializable {}
}
