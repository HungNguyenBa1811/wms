package com.hung.wms.concurrency;

import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.service.InventoryService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import static org.assertj.core.api.Assertions.assertThat;

class InventoryLotPaginationTest extends ConcurrencyTestSupport {
    @Autowired
    private InventoryService inventory;

    @Test
    void totalPagesCountProductsAndSumAllTheirLotsBeforeSorting() {
        String warehouse = newWarehouse().getId();
        String product = newProduct();
        String other = newProduct();
        for (int i = 0; i < 2; i++) {
            var line = new LotReceipt(product, "LOT-" + i, null, 4);
            inbound.receive(new InboundReceipt(UUID.randomUUID().toString(), warehouse, SEED_USER_ID, SEED_USERNAME, List.of(line)));
        }
        var line = new LotReceipt(other, "LOT-0", null, 6);
        inbound.receive(new InboundReceipt(UUID.randomUUID().toString(), warehouse, SEED_USER_ID, SEED_USERNAME, List.of(line)));

        var filter = new InventorySearchRequest();
        filter.setWarehouseId(warehouse);
        var page = PageRequest.of(0, 1, Sort.by("quantity").descending());
        var first = inventory.findAllInventories(filter, page);
        assertThat(first.getTotalElements()).isEqualTo(2);
        assertThat(first.getTotalPages()).isEqualTo(2);
        var total = first.getContent().get(0);
        assertThat(total.getWarehouseId()).isEqualTo(warehouse);
        assertThat(total.getProductId()).isEqualTo(product);
        assertThat(total.getQuantity()).isEqualTo(8L);
        assertThat(inventory.findAllInventories(filter, page.next()).getContent().get(0).getQuantity()).isEqualTo(6L);
        filter.setProductId(product);
        assertThat(inventory.findAllInventories(filter, page).getTotalElements()).isEqualTo(1);
    }

    @Test
    void expiryTiesAndUndatedLotsAcrossPagesMatchTheFullOrderedList() {
        String warehouse = newWarehouse().getId();
        String product = newProduct();
        LocalDate expiry = LocalDate.now().plusMonths(1);
        // Both the equal-date group and the undated group span page boundaries.
        for (int i = 0; i < 9; i++) {
            LocalDate date = i % 2 == 0 ? expiry : null;
            if (i == 0) date = expiry.plusDays(1);
            var line = new LotReceipt(product, "LOT-" + i, date, 1);
            inbound.receive(new InboundReceipt(UUID.randomUUID().toString(), warehouse, SEED_USER_ID, SEED_USERNAME, List.of(line)));
        }

        var expected = lots(warehouse, product).stream()
                .sorted(Comparator.comparing(InventoryLotEntity::getExpiryDate, Comparator.nullsLast(LocalDate::compareTo))
                        .thenComparing(InventoryLotEntity::getId))
                .map(InventoryLotEntity::getId).toList();
        var filter = new InventoryLotSearchRequest();
        filter.setWarehouseId(warehouse);
        filter.setProductId(product);
        var actual = new ArrayList<String>();
        for (int page = 0; page < 5; page++) {
            var result = inventory.findAllLots(filter, PageRequest.of(page, 2, Sort.by("expiryDate")));
            assertThat(result.getTotalElements()).isEqualTo(9);
            assertThat(result.getTotalPages()).isEqualTo(5);
            result.getContent().stream().map(InventoryLotResponse::getId).forEach(actual::add);
        }
        assertThat(actual).doesNotHaveDuplicates().containsExactlyElementsOf(expected);
    }
}
