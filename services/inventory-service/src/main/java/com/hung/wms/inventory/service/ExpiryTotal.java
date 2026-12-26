package com.hung.wms.inventory.service;

import java.time.LocalDate;

public record ExpiryTotal(LocalDate expiryDate, Long totalQuantity, Long lotCount) {}
