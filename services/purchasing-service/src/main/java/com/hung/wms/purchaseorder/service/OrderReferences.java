package com.hung.wms.purchaseorder.service;

import com.hung.wms.purchaseorder.entity.OrderReferenceEntity;
import com.hung.wms.purchaseorder.repository.OrderReferenceRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
public class OrderReferences {
    // Only matters when an instance dies while creating an order
    private static final Duration LIFETIME = Duration.ofMinutes(5);

    private final OrderReferenceRepository repository;
    private final TransactionTemplate newTransaction;

    public OrderReferences(OrderReferenceRepository repository, PlatformTransactionManager transactionManager) {
        this.repository = repository;
        newTransaction = new TransactionTemplate(transactionManager);
        newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public static String product(String id) {
        return "product:" + id;
    }

    public static String warehouse(String id) {
        return "warehouse:" + id;
    }

    // Committed before the work starts, so a delete handled by another instance sees it
    public <T> T hold(Set<String> references, Supplier<T> work) {
        LocalDateTime expiresAt = LocalDateTime.now().plus(LIFETIME);
        List<OrderReferenceEntity> held = newTransaction.execute(tx -> repository.saveAll(
                references.stream().map(reference -> new OrderReferenceEntity(reference, expiresAt)).toList()));
        // Called inside a transaction: keep the references until it commits or rolls back
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    release(held);
                }
            });
            return work.get();
        }
        try {
            return work.get();
        } finally {
            release(held);
        }
    }

    public boolean inProgress(String reference) {
        return repository.existsByReferenceAndExpiresAtAfter(reference, LocalDateTime.now());
    }

    @EventListener(ApplicationReadyEvent.class)
    public void deleteExpired() {
        newTransaction.executeWithoutResult(tx -> repository.deleteExpired(LocalDateTime.now()));
    }

    private void release(List<OrderReferenceEntity> held) {
        try {
            newTransaction.executeWithoutResult(tx -> repository.deleteAllByIdInBatch(
                    held.stream().map(OrderReferenceEntity::getId).toList()));
        } catch (RuntimeException ex) {
            // The order is already saved or rejected: do not change that result
            log.warn("Order references stay until they expire", ex);
        }
    }
}
