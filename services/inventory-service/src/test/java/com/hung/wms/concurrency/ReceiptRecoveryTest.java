package com.hung.wms.concurrency;

import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.service.InboundReceiptService;
import com.hung.wms.InventoryServiceApplication;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiptRecoveryTest extends ConcurrencyTestSupport {
    @Value("${spring.datasource.url}")
    private String url;

    private static InboundReceipt receipt(String warehouse, String product) {
        // Independent IDs for each test, reproducible in the child JVM.
        return new InboundReceipt(product, warehouse, SEED_USER_ID, SEED_USERNAME,
                List.of(new LotReceipt(product, "LOT", null, 7)));
    }

    private void assertPostedOnce(InboundReceipt r) {
        String product = r.items().get(0).productId();
        assertThat(inbound.findByOrderId(r.orderId())).contains(r);
        assertThat(inventoryQuantity(r.warehouseId(), product)).isEqualTo(7);
        assertThat(stockMovementCount(r.warehouseId(), product)).isOne();
    }

    @Test
    void deadlockRollsBackVictimAndBothReceiptsCanBeRetried() {
        String warehouse = newWarehouse().getId();
        var a = receipt(warehouse, newProduct());
        var b = receipt(warehouse, newProduct());
        var barrier = new CyclicBarrier(2);
        var results = outcomes(runTogether(List.of(
                () -> postThenLock(a, b, barrier),
                () -> postThenLock(b, a, barrier))));
        assertThat(successCount(results)).isOne();
        int victim = results.get(0) == null ? 1 : 0;
        assertDeadlock(results.get(victim));
        var rolledBack = victim == 0 ? a : b;
        assertThat(inbound.findByOrderId(rolledBack.orderId())).isEmpty();
        assertThat(inventoryQuantity(warehouse, rolledBack.orderId())).isZero();
        assertThat(stockMovementCount(warehouse, rolledBack.orderId())).isZero();
        inbound.receive(a);
        inbound.receive(b);
        assertPostedOnce(a);
        assertPostedOnce(b);
    }

    private static void assertDeadlock(Throwable cause) {
        while (!(cause instanceof SQLException) && cause.getCause() != null) cause = cause.getCause();
        assertThat(cause).isInstanceOf(SQLException.class);
        assertThat(((SQLException) cause).getErrorCode()).isEqualTo(1213);
    }

    // Force a real InnoDB cycle after both postings, without changing production lock order.
    private void postThenLock(InboundReceipt first, InboundReceipt other, CyclicBarrier barrier) {
        transactionTemplate.executeWithoutResult(tx -> {
            inbound.receive(first);
            try {
                barrier.await(15, TimeUnit.SECONDS);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            inbound.findByOrderId(other.orderId());
        });
    }

    @Test
    void killInstanceBeforeCommitAndReplayBothReceipts(@TempDir Path temp) throws Exception {
        String warehouse = newWarehouse().getId();
        var committed = receipt(warehouse, newProduct());
        var pending = receipt(warehouse, newProduct());
        // Java argument file avoids the Windows command length limit.
        String cp = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Path args = Files.writeString(temp.resolve("classpath"), "-cp \"" + cp.replace('\\', '/') + "\"");
        var child = new ProcessBuilder(ProcessHandle.current().info().command().orElseThrow(),
                "@" + args, ReceiptRecoveryTest.class.getName(), url, warehouse,
                committed.orderId(), pending.orderId()).redirectErrorStream(true).start();
        try {
            var ready = async(() -> {
                try (var reader = new BufferedReader(new InputStreamReader(child.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.equals("POSTED_BEFORE_COMMIT")) return true;
                        System.out.println(line);
                    }
                    return false;
                }
            });
            assertThat(ready.get(90, TimeUnit.SECONDS)).isTrue();
            inbound.receive(committed);
            assertPostedOnce(committed);
            var retries = runTogether(4, () -> inbound.receive(pending));
            assertBlocked(retries.get(0));
            assertThat(child.isAlive()).isTrue();
            child.destroyForcibly();
            assertThat(child.waitFor(10, TimeUnit.SECONDS)).isTrue();
            // When the insert rolls back, InnoDB can deadlock competing waiters.
            // Replay only 1213 victims in fresh transactions, as a client would.
            var results = outcomes(retries);
            assertThat(successCount(results)).isPositive();
            assertPostedOnce(pending);
            for (Throwable failure : results) {
                if (failure == null) continue;
                assertDeadlock(failure);
                inbound.receive(pending);
            }
            assertPostedOnce(pending);
            assertPostedOnce(committed);
        } finally {
            if (child.isAlive()) child.destroyForcibly().waitFor(10, TimeUnit.SECONDS);
        }
    }

    public static void main(String[] args) {
        try (var context = new SpringApplicationBuilder(InventoryServiceApplication.class)
                .web(WebApplicationType.NONE).run("--spring.datasource.url=" + args[0],
                        "--spring.jpa.hibernate.ddl-auto=validate", "--spring.sql.init.mode=never",
                        "--spring.quartz.auto-startup=false", "--spring.quartz.jdbc.initialize-schema=never",
                        "--eureka.client.enabled=false", "--spring.rabbitmq.listener.simple.auto-startup=false", "--logging.level.root=WARN")) {
            var service = context.getBean(InboundReceiptService.class);
            service.receive(receipt(args[1], args[2]));
            context.getBean(TransactionTemplate.class).executeWithoutResult(tx -> {
                service.receive(receipt(args[1], args[3]));
                tx.flush();
                System.out.println("POSTED_BEFORE_COMMIT");
                try {
                    Thread.sleep(60000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                tx.setRollbackOnly();
            });
        }
    }
}
