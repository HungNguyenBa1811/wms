package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.exception.BadRequestException;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.dto.internal.LotReceipt;
import com.hung.wms.inventory.entity.InventoryReceiptEntity;
import com.hung.wms.inventory.repository.InventoryReceiptRepository;
import com.hung.wms.inventory.service.InboundReceiptService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class InboundReceiptServiceImpl implements InboundReceiptService {
    private final InventoryReceiptRepository receipts;
    private final ReceiptPostingService posting;
    private final JsonMapper json;

    @Override
    @Transactional
    public InboundReceipt receive(InboundReceipt receipt) {
        if (receipt.items().stream().map(LotReceipt::productId).distinct().count() != receipt.items().size())
            throw new BadRequestException("receipt.duplicateProduct");

        var claim = new InventoryReceiptEntity(receipt.orderId(), json.writeValueAsString(receipt));
        receipts.claim(claim);
        var saved = receipts.findByIdForUpdate(receipt.orderId()).orElseThrow();
        if (!saved.getClaimId().equals(claim.getClaimId())) return read(saved);
        posting.post(receipt);
        return receipt;
    }

    @Override
    @Transactional
    public Optional<InboundReceipt> findByOrderId(String orderId) {
        return receipts.findByIdForUpdate(orderId).map(this::read);
    }

    private InboundReceipt read(InventoryReceiptEntity saved) {
        return json.readValue(saved.getPayload(), InboundReceipt.class);
    }
}
