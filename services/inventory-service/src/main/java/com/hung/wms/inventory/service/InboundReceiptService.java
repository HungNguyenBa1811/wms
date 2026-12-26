package com.hung.wms.inventory.service;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.inventory.entity.InventoryReceiptEntity;
import com.hung.wms.inventory.repository.InventoryReceiptRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class InboundReceiptService {
    private final InventoryReceiptRepository receipts;
    private final ReceiptPostingService posting;
    private final JsonMapper json;

    @Transactional
    public void receive(InboundReceipt receipt) {
        if (receipt.items().stream().map(LotReceipt::productId).distinct().count() != receipt.items().size())
            throw new BadRequestException("Duplicate product in receipt");

        var claim = new InventoryReceiptEntity(receipt.orderId(), json.writeValueAsString(receipt));
        receipts.claim(claim);
        var saved = receipts.findByIdForUpdate(receipt.orderId()).orElseThrow();
        requireSameReceipt(saved, claim.getPayload());
        if (!saved.getClaimId().equals(claim.getClaimId())) return;

        posting.post(receipt);
    }

    @Transactional
    public boolean isPosted(InboundReceipt expected) {
        var saved = receipts.findByIdForUpdate(expected.orderId());
        if (saved.isEmpty()) return false;
        requireSameReceipt(saved.get(), json.writeValueAsString(expected));
        return true;
    }

    private void requireSameReceipt(InventoryReceiptEntity saved, String expectedPayload) {
        if (!saved.getPayload().equals(expectedPayload))
            throw new InvalidStateException("Receipt already applied with different data");
    }
}
