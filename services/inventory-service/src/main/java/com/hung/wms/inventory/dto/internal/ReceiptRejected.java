package com.hung.wms.inventory.dto.internal;

import java.util.List;

/** Nothing was written for this receipt. The reason is a message key, translated by Purchasing for each reader. */
public record ReceiptRejected(InboundReceipt receipt, String reason, List<Object> args) {}
