package com.hung.wms.inventory.controller;

import com.hung.wms.common.config.ReceiptProperties;
import com.hung.wms.common.exception.AppException;
import com.hung.wms.common.security.AuthenticatedUser;
import com.hung.wms.inventory.dto.internal.InboundReceipt;
import com.hung.wms.inventory.service.InboundReceiptService;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.warehouse.service.WarehouseLookupService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@Hidden
@RestController
@RequiredArgsConstructor
public class InternalInventoryController {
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

    @PostMapping("/internal/receipts/posted")
    public boolean receiptPosted(@Valid @RequestBody InboundReceipt receipt) {
        return receipts.isPosted(receipt);
    }

    // Trusts the receiver named in the receipt: only Purchasing knows the key
    @PostMapping("/internal/receipts")
    public String receive(@Valid @RequestBody InboundReceipt receipt,
                          @RequestHeader(value = "X-WMS-Receipt-Key", defaultValue = "") String key) {
        String receiptKey = receiptProperties.receiptKey();
        if (receiptKey.length() < 32 || !MessageDigest.isEqual(receiptKey.getBytes(StandardCharsets.UTF_8),
                key.getBytes(StandardCharsets.UTF_8)))
            throw new AppException(HttpStatus.FORBIDDEN, "receipt.invalidCredentials");
        actAs(new AuthenticatedUser(receipt.userId(), receipt.username(), null));
        receipts.receive(receipt);
        return receipt.orderId();
    }

    // JPA auditing takes created_by from the security context
    private void actAs(AuthenticatedUser receiver) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(receiver, null, List.of()));
        SecurityContextHolder.setContext(context);
    }
}
