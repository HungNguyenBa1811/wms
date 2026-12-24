package com.hung.wms.stockmovement.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.service.InboundReceipt;
import com.hung.wms.inventory.service.LotReceipt;
import com.hung.wms.stockmovement.dto.request.StockMovementSearchRequest;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.mapper.StockMovementMapper;
import com.hung.wms.stockmovement.repository.specification.StockMovementSpecification;
import com.hung.wms.stockmovement.repository.StockMovementRepository;
import com.hung.wms.stockmovement.enums.MovementType;
import com.hung.wms.stockmovement.service.InboundTotal;
import com.hung.wms.stockmovement.service.StockMovementService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StockMovementServiceImpl implements StockMovementService {
    @Autowired
    private StockMovementRepository stockMovementRepository;

    @Autowired
    private StockMovementMapper stockMovementMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> findAllStockMovements(StockMovementSearchRequest request, Pageable pageable) {
        Page<StockMovementEntity> stockMovementEntityPage = stockMovementRepository
                .findAll(StockMovementSpecification.search(request), pageable);
        return new PageResponse<>(stockMovementEntityPage.map(stockMovementMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public StockMovementResponse findStockMovementById(String id) {
        StockMovementEntity stockMovement = stockMovementRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock movement not found with id: " + id));
        return stockMovementMapper.toResponse(stockMovement);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordInboundMovements(InboundReceipt receipt, Map<String, InventoryLotEntity> lotsByProduct) {
        for (LotReceipt line : receipt.items()) {
            InventoryLotEntity lot = lotsByProduct.get(line.productId());
            stockMovementRepository.save(stockMovementMapper.toInboundMovement(receipt, lot, line.quantity()));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<InboundTotal> sumInboundByDate(LocalDate date) {
        return stockMovementRepository.sumByType(MovementType.IN, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }
}
