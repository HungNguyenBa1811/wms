package com.hung.wms.purchaseorder.dto.internal;

import java.math.BigDecimal;

public record SupplierOrderValue(String supplierId, BigDecimal value) {}
