package com.hung.wms.inventory.dto.internal;

import java.time.LocalDate;

public record ExpiryTotal(LocalDate expiryDate, Long totalQuantity, Long lotCount) {}
