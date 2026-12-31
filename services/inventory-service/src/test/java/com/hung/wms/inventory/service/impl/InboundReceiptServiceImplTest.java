package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.entity.InventoryReceiptEntity;
import com.hung.wms.inventory.repository.InventoryReceiptRepository;
import com.hung.wms.inventory.service.InboundReceiptService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class InboundReceiptServiceImplTest {
    private final InventoryReceiptRepository receipts = mock(InventoryReceiptRepository.class);
    private final ReceiptPostingService posting = mock(ReceiptPostingService.class);
    private final JsonMapper json = JsonMapper.builder().build();
    private final InboundReceiptService service = new InboundReceiptServiceImpl(receipts, posting, json);

    private InboundReceipt receipt(String lot) {
        return new InboundReceipt("po-1", "w-1", "u-1", "staff",
                List.of(new LotReceipt("p-1", lot, null, 5)));
    }

    @Test
    void secondReceiptForAnOrderReturnsTheOneOnRecord() {
        var original = receipt("LOT-1");
        when(receipts.findByIdForUpdate("po-1")).thenReturn(Optional.of(
                new InventoryReceiptEntity("po-1", json.writeValueAsString(original))));

        assertThat(service.receive(receipt("LOT-2"))).isEqualTo(original);
        assertThat(service.findByOrderId("po-1")).contains(original);
        verifyNoInteractions(posting);
    }

    @Test
    void duplicateProductIsRefused() {
        var line = new LotReceipt("p-1", "LOT-1", null, 5);
        assertThatThrownBy(() -> service.receive(new InboundReceipt("po-1", "w-1", "u-1", "staff", List.of(line, line))))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(receipts, posting);
    }

    @Test
    void missingReceiptIsNotPosted() {
        assertThat(service.findByOrderId("po-1")).isEmpty();
        verifyNoInteractions(posting);
    }
}
