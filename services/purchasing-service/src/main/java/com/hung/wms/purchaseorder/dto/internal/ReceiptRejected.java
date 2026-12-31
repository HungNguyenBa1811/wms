package com.hung.wms.purchaseorder.dto.internal;

import java.util.List;

/** Inventory wrote nothing for this receipt. */
public record ReceiptRejected(InboundReceipt receipt, String reason, List<Object> args) {}
