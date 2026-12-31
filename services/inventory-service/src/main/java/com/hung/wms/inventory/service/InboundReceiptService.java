package com.hung.wms.inventory.service;

import com.hung.wms.inventory.dto.internal.InboundReceipt;
import java.util.Optional;

public interface InboundReceiptService {
    /** Adds the stock once per order. Returns the receipt on record, which is the earlier one if the order already has it. */
    InboundReceipt receive(InboundReceipt receipt);

    Optional<InboundReceipt> findByOrderId(String orderId);
}
