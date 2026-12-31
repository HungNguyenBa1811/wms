package com.hung.wms.concurrency;

import com.hung.wms.common.exception.ResourceDuplicateException;
import com.hung.wms.warehouse.dto.request.WarehouseRequest;
import java.util.concurrent.Future;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tạo trùng mã song song")
class DuplicateCodeConcurrencyTest extends ConcurrencyTestSupport {

    @Test
    @DisplayName("2 request tạo warehouse cùng warehouseCode: 1 thành công, 1 nhận 409")
    void createWarehouseWithSameCode_loserGetsDuplicate() {
        String code = "DUP-" + UUID.randomUUID().toString().substring(0, 8);

        HeldTransaction first = holdTransaction(() -> warehouseService.createWarehouse(warehouseRequest(code)));
        Future<Void> second = async(() -> {
            warehouseService.createWarehouse(warehouseRequest(code));
        });

        letItRun(second);
        Throwable firstResult = first.commit();
        Throwable secondResult = outcome(second);

        assertOneWinsOtherDuplicate(firstResult, secondResult);
    }

    @Test
    @DisplayName("2 kho cùng đổi sang một warehouseCode: 1 thành công, 1 nhận 409")
    void renameWarehousesToSameCode_loserGetsDuplicate() {
        String code = "DUP-" + UUID.randomUUID().toString().substring(0, 8);
        String firstId = newWarehouse().getId();
        String secondId = newWarehouse().getId();

        HeldTransaction first = holdTransaction(() -> warehouseService.updateWarehouse(firstId, warehouseRequest(code)));
        Future<Void> second = async(() -> {
            warehouseService.updateWarehouse(secondId, warehouseRequest(code));
        });

        letItRun(second);
        Throwable firstResult = first.commit();

        assertOneWinsOtherDuplicate(firstResult, outcome(second));
    }

    private static void assertOneWinsOtherDuplicate(Throwable first, Throwable second) {
        assertThat(first == null ^ second == null)
                .as("exactly one request should succeed, got first=%s second=%s", first, second)
                .isTrue();
        Throwable loser = first != null ? first : second;
        assertThat(loser).isInstanceOf(ResourceDuplicateException.class);
    }

    private static WarehouseRequest warehouseRequest(String code) {
        WarehouseRequest request = new WarehouseRequest();
        request.setWarehouseCode(code);
        request.setName("Duplicate test");
        request.setLocation("Test");
        return request;
    }
}
