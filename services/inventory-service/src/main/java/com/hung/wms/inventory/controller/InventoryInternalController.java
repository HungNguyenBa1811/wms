package com.hung.wms.inventory.controller;

import com.hung.wms.common.config.ReceiptProperties;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.inventory.service.InboundReceipt;
import com.hung.wms.inventory.service.InboundReceiptService;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequiredArgsConstructor
public class InventoryInternalController {
    private final InventoryService inventory;
    private final InboundReceiptService receipts;
    private final WarehouseLookupService warehouses;
    private final ReceiptProperties receiptProperties;

    @GetMapping("/internal/products/{id}/in-stock")
    public boolean inStock(@PathVariable String id) {
        return inventory.hasStockForProduct(id);
    }

    @GetMapping("/internal/warehouses/{id}/active")
    @Transactional
    public boolean active(@PathVariable String id) {
        return warehouses.findActiveByIdForShare(id).filter(w -> w.getId().equals(id)).isPresent();
    }

    // A user token alone must never allow a client to supply arbitrary stock quantities.
    @PostMapping("/internal/receipts")
    public String receive(@Valid @RequestBody InboundReceipt receipt,
                          @RequestHeader(value = "X-WMS-Receipt-Key", defaultValue = "") String key,
                          @AuthenticationPrincipal AuthenticatedUser user) {
        String receiptKey = receiptProperties.receiptKey();
        if (receiptKey.length() < 32 || !MessageDigest.isEqual(receiptKey.getBytes(StandardCharsets.UTF_8),
                key.getBytes(StandardCharsets.UTF_8)) || !user.id().equals(receipt.userId()))
            throw new AppException(HttpStatus.FORBIDDEN, "Invalid receipt credentials");
        receipts.receive(receipt);
        return receipt.orderId();
    }
}
