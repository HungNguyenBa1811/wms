package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.mapper.InventoryMapper;
import com.hung.wms.inventory.repository.InventoryLotRepository;
import com.hung.wms.inventory.service.LotReceipt;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryServiceImpl (unit, Mockito)")
class InventoryServiceImplTest {
    private static final String WAREHOUSE_ID = "warehouse-1";
    private static final String PRODUCT_A = "product-a";
    private static final String PRODUCT_B = "product-b";

    @Mock
    private InventoryLotRepository inventoryLotRepository;
    @Mock
    private InventoryMapper inventoryMapper;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    @Nested
    @DisplayName("receive")
    class Receive {
        private final LocalDate expiry = LocalDate.now().plusMonths(6);

        @Test
        @DisplayName("Upsert lots and return each product with its lot")
        void upsertsLotsBeforeCheckingExpiry() {
            // given
            List<LotReceipt> receipts = List.of(
                    new LotReceipt(PRODUCT_A, "LOT-A", expiry, 5),
                    new LotReceipt(PRODUCT_B, "LOT-B", null, 2));
            InventoryLotEntity lotA = lot(PRODUCT_A, "LOT-A", expiry);
            InventoryLotEntity lotB = lot(PRODUCT_B, "LOT-B", null);
            when(inventoryLotRepository.findAllForReceive(eq(WAREHOUSE_ID), any(), any())).thenReturn(List.of(lotB, lotA));

            // when
            Map<String, InventoryLotEntity> lots = inventoryService.receive(WAREHOUSE_ID, receipts);

            InOrder order = inOrder(inventoryLotRepository);
            order.verify(inventoryLotRepository).addLotQuantities(WAREHOUSE_ID, receipts);
            order.verify(inventoryLotRepository).findAllForReceive(eq(WAREHOUSE_ID), any(), any());
            assertThat(lots).containsExactly(Map.entry(PRODUCT_A, lotA), Map.entry(PRODUCT_B, lotB));
        }

        @Test
        @DisplayName("lô đã có với hạn khác -> InvalidStateException (409), data có cả 2 ngày")
        void differentExpiryIsConflict() {
            // given
            LocalDate stored = expiry.minusDays(10);
            when(inventoryLotRepository.findAllForReceive(eq(WAREHOUSE_ID), any(), any()))
                    .thenReturn(List.of(lot(PRODUCT_A, "LOT-A", stored)));

            // when / then
            assertThatThrownBy(() -> inventoryService.receive(WAREHOUSE_ID, List.of(new LotReceipt(PRODUCT_A, "LOT-A", expiry, 5))))
                    .isInstanceOf(InvalidStateException.class)
                    .hasMessage("Lot LOT-A of product product-a already exists with a different expiry date")
                    .extracting("data").asInstanceOf(InstanceOfAssertFactories.MAP)
                    .containsEntry("productId", PRODUCT_A)
                    .containsEntry("lotNumber", "LOT-A")
                    .containsEntry("existingExpiryDate", stored)
                    .containsEntry("receivedExpiryDate", expiry);
        }

        @Test
        @DisplayName("lô đã có không hạn, lần nhận sau gửi kèm hạn -> 409 (null cũng là 1 giá trị hạn)")
        void nullVersusDateIsConflict() {
            // given
            when(inventoryLotRepository.findAllForReceive(eq(WAREHOUSE_ID), any(), any()))
                    .thenReturn(List.of(lot(PRODUCT_A, "LOT-A", null)));

            // when / then
            assertThatThrownBy(() -> inventoryService.receive(WAREHOUSE_ID, List.of(new LotReceipt(PRODUCT_A, "LOT-A", expiry, 5))))
                    .isInstanceOf(InvalidStateException.class);
        }

        @Test
        @DisplayName("cùng mã lô ở 2 product khác nhau là 2 lô khác nhau, không lẫn hạn")
        void sameLotNumberDifferentProducts() {
            // given
            InventoryLotEntity lotA = lot(PRODUCT_A, "LOT-1", expiry);
            InventoryLotEntity lotB = lot(PRODUCT_B, "LOT-1", null);
            when(inventoryLotRepository.findAllForReceive(eq(WAREHOUSE_ID), any(), any())).thenReturn(List.of(lotA, lotB));

            // when
            Map<String, InventoryLotEntity> lots = inventoryService.receive(WAREHOUSE_ID, List.of(
                    new LotReceipt(PRODUCT_A, "LOT-1", expiry, 1),
                    new LotReceipt(PRODUCT_B, "LOT-1", null, 1)));

            // then
            assertThat(lots).containsEntry(PRODUCT_A, lotA).containsEntry(PRODUCT_B, lotB);
        }
    }

    @Nested
    @DisplayName("findAllLots")
    class FindAllLots {
        @Test
        @DisplayName("sort theo expiryDate -> NULLS LAST (FEFO: lô không hạn xếp cuối), giữ page / size và các sort khác")
        void expirySortPutsNullsLast() {
            Pageable used = queryLots(Sort.by(Sort.Order.asc("expiryDate"), Sort.Order.desc("quantity")));
            assertThat(used.getPageNumber()).isEqualTo(2);
            assertThat(used.getPageSize()).isEqualTo(10);
            assertThat(used.getSort()).containsExactly(Sort.Order.asc("expiryDate").nullsLast(),
                    Sort.Order.desc("quantity"), Sort.Order.asc("id"));
        }

        @Test
        void preservesExplicitIdDirectionWithoutAddingAnotherId() {
            Pageable used = queryLots(Sort.by(Sort.Order.asc("expiryDate"), Sort.Order.desc("id")));
            assertThat(used.getSort()).containsExactly(Sort.Order.asc("expiryDate").nullsLast(), Sort.Order.desc("id"));
        }

        @Test
        void leavesNonExpirySortUnchanged() {
            assertThat(queryLots(Sort.by("quantity")).getSort()).containsExactly(Sort.Order.asc("quantity"));
        }

        private Pageable queryLots(Sort sort) {
            when(inventoryLotRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(Page.empty());
            inventoryService.findAllLots(new InventoryLotSearchRequest(), PageRequest.of(2, 10, sort));
            ArgumentCaptor<Pageable> used = ArgumentCaptor.forClass(Pageable.class);
            verify(inventoryLotRepository).findAll(any(Specification.class), used.capture());
            return used.getValue();
        }
    }

    private static InventoryLotEntity lot(String productId, String lotNumber, LocalDate expiryDate) {
        InventoryLotEntity lot = new InventoryLotEntity();
        lot.setProductId(productId);
        lot.setLotNumber(lotNumber);
        lot.setExpiryDate(expiryDate);
        return lot;
    }
}
