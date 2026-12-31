package com.hung.wms.inventory.service;

import com.hung.wms.inventory.dto.internal.InboundReceipt;

public interface InboundReceiptService {
    void receive(InboundReceipt receipt);

    boolean isPosted(InboundReceipt expected);
}
