package com.hung.wms.purchaseorder.service;

import java.math.BigDecimal;

public record SupplierOrderValue(String supplierId, BigDecimal value) {}
