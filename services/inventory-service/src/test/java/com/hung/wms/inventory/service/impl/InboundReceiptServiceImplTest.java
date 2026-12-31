package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.exception.InvalidStateException;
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
    void lateReceiptCannotConfirmAnotherLotForTheSameOrder() {
        var original = receipt("LOT-1");
        var replacement = receipt("LOT-2");
        when(receipts.findByIdForUpdate("po-1")).thenReturn(Optional.of(
                new InventoryReceiptEntity("po-1", json.writeValueAsString(original))));

        assertThatThrownBy(() -> service.isPosted(replacement))
                .isInstanceOf(InvalidStateException.class);
        assertThat(service.isPosted(original)).isTrue();
        verifyNoInteractions(posting);
    }

    @Test
    void missingReceiptIsNotPosted() {
        assertThat(service.isPosted(receipt("LOT-1"))).isFalse();
        verifyNoInteractions(posting);
    }
}
