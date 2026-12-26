package com.hung.wms.inventory.controller;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory-lots")
public class InventoryLotController {
    @Autowired
    private InventoryService inventoryService;

    @GetMapping
    public ResponseEntity<PageResponse<InventoryLotResponse>> getInventoryLots(
            @Valid InventoryLotSearchRequest inventoryLotSearchRequest,
            @PageableDefault(size = 20, sort = "expiryDate", direction = Sort.Direction.ASC) Pageable pageable) {
        PageResponse<InventoryLotResponse> result = inventoryService.findAllLots(inventoryLotSearchRequest, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InventoryLotResponse> getInventoryLotById(@PathVariable String id) {
        InventoryLotResponse result = inventoryService.findLotById(id);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }
}
