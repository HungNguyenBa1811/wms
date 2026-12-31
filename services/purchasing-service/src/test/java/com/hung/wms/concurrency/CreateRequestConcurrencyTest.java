package com.hung.wms.concurrency;

import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.repository.specification.PurchaseOrderSpecification;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderSearchRequest;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Hai request tạo PO cùng khóa chạy song song")
class CreateRequestConcurrencyTest extends ConcurrencyTestSupport {
    @Test
    @DisplayName("request sau chờ request đầu commit rồi nhận đúng đơn đó")
    void theSecondRequestReturnsTheOrderOfTheFirst() throws Exception {
        String supplierId = newSupplier().getId();
        PurchaseOrderRequest request = purchaseOrderRequest(supplierId, newWarehouse());
        request.getItems().add(itemRequest(newProduct(), 3));
        UUID key = UUID.randomUUID();
        AtomicReference<String> firstId = new AtomicReference<>();

        HeldTransaction first = holdTransaction(() ->
                firstId.set(purchaseOrderService.createPurchaseOrder(request, key).getId()));
        Future<String> second = async(() -> purchaseOrderService.createPurchaseOrder(request, key).getId());

        assertBlocked(second);
        assertThat(first.commit()).isNull();
        assertThat(second.get(10, TimeUnit.SECONDS)).isEqualTo(firstId.get());
        PurchaseOrderSearchRequest search = new PurchaseOrderSearchRequest();
        search.setSupplierId(supplierId);
        assertThat(purchaseOrderRepository.count(PurchaseOrderSpecification.search(search))).isEqualTo(1);
    }
}
