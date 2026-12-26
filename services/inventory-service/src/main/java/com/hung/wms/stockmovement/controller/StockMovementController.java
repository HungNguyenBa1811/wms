package com.hung.wms.stockmovement.controller;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.stockmovement.dto.request.StockMovementSearchRequest;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.service.StockMovementService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/stock-movements")
public class StockMovementController {
    @Autowired
    private StockMovementService stockMovementService;

    @GetMapping
    public ResponseEntity<PageResponse<StockMovementResponse>> getStockMovement(
            @Valid StockMovementSearchRequest stockMovementSearchRequest,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        PageResponse<StockMovementResponse> result = stockMovementService.findAllStockMovements(stockMovementSearchRequest, pageable);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportStockMovements(@Valid StockMovementSearchRequest stockMovementSearchRequest) {
        String csv = stockMovementService.exportStockMovements(stockMovementSearchRequest);
        return ResponseEntity.status(HttpStatus.OK)
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"stock-movements.csv\"")
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockMovementResponse> getStockMovementById(@PathVariable String id) {
        StockMovementResponse result = stockMovementService.findStockMovementById(id);
        return ResponseEntity.status(HttpStatus.OK).body(result);
    }
}
