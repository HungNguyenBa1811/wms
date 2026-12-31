package com.hung.wms.purchaseorder.service.impl;

import com.hung.wms.purchaseorder.entity.OrderReferenceEntity;
import com.hung.wms.purchaseorder.repository.OrderReferenceRepository;
import com.hung.wms.purchaseorder.service.OrderReferenceService;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class OrderReferenceServiceImplTest {
    private static final String PRODUCT = OrderReferenceService.product("p-1");

    @Autowired
    private OrderReferenceService references;
    @Autowired
    private OrderReferenceRepository repository;
    @Autowired
    private TransactionTemplate transaction;

    @AfterEach
    void clear() {
        repository.deleteAll();
    }

    @Test
    void otherConnectionsSeeTheReferenceBeforeTheOrderCommits() {
        boolean seen = transaction.execute(tx -> references.hold(Set.of(PRODUCT),
                () -> CompletableFuture.supplyAsync(() -> references.inProgress(PRODUCT)).join()));

        assertThat(seen).isTrue();
        assertThat(references.inProgress(PRODUCT)).isFalse();
    }

    @Test
    void finishingOneOrderKeepsTheReferenceOfAnother() {
        references.hold(Set.of(PRODUCT), () -> {
            references.hold(Set.of(PRODUCT), () -> null);
            assertThat(references.inProgress(PRODUCT)).isTrue();
            return null;
        });
        assertThat(repository.count()).isZero();
    }

    @Test
    void failedOrderReleasesItsReference() {
        assertThatThrownBy(() -> references.hold(Set.of(PRODUCT), () -> {
            throw new IllegalStateException("rejected");
        })).hasMessage("rejected");
        assertThat(repository.count()).isZero();
    }

    @Test
    void referenceOfADeadInstanceExpires() {
        repository.save(new OrderReferenceEntity(PRODUCT, LocalDateTime.now().minusSeconds(1)));
        assertThat(references.inProgress(PRODUCT)).isFalse();

        references.deleteExpired();
        assertThat(repository.count()).isZero();
    }
}
