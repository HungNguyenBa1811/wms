package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.LotExpiryMismatchException;
import com.hung.wms.common.exception.ResourceNotFoundException;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.dto.response.StockSummaryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.mapper.InventoryMapper;
import com.hung.wms.inventory.repository.InventoryLotRepository;
import com.hung.wms.inventory.repository.InventoryRepository;
import com.hung.wms.inventory.repository.specification.InventoryLotSpecification;
import com.hung.wms.inventory.repository.specification.InventorySpecification;
import com.hung.wms.inventory.service.ExpiryTotal;
import com.hung.wms.inventory.service.InventoryService;
import com.hung.wms.inventory.service.LotReceipt;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class InventoryServiceImpl implements InventoryService {
    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryLotRepository inventoryLotRepository;

    @Autowired
    private InventoryMapper inventoryMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryResponse> findAllInventories(InventorySearchRequest request, Pageable pageable) {
        Sort sort = pageable.getSort();
        if (pageable.isPaged() && sort.getOrderFor("id") == null) {
            pageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort.and(Sort.by("id")));
        }
        Page<InventoryEntity> inventoryEntityPage = inventoryRepository
                .findAll(InventorySpecification.search(request), pageable);
        return new PageResponse<>(inventoryEntityPage.map(inventoryMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryLotResponse> findAllLots(InventoryLotSearchRequest request, Pageable pageable) {
        Page<InventoryLotEntity> lotPage = inventoryLotRepository
                .findAll(InventoryLotSpecification.search(request), stableExpiryOrder(pageable));
        return new PageResponse<>(lotPage.map(inventoryMapper::toLotResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryLotResponse findLotById(String id) {
        InventoryLotEntity lot = inventoryLotRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory lot not found with id: " + id));
        return inventoryMapper.toLotResponse(lot);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockSummaryResponse> summarizeByWarehouse(String productId) {
        return inventoryLotRepository.sumByWarehouse(StringUtils.hasText(productId) ? productId : null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpiryTotal> sumByExpiryDate(String warehouseId) {
        return inventoryLotRepository.sumByExpiryDate(StringUtils.hasText(warehouseId) ? warehouseId : null);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStockForProduct(String productId) {
        return inventoryLotRepository.existsByProductIdAndQuantityGreaterThan(productId, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStockForWarehouse(String warehouseId) {
        return inventoryLotRepository.existsByWarehouse_IdAndQuantityGreaterThan(warehouseId, 0);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<String, InventoryLotEntity> receive(String warehouseId, List<LotReceipt> receipts) {
        inventoryLotRepository.addLotQuantities(warehouseId, receipts);

        Set<String> productIds = receipts.stream().map(LotReceipt::productId).collect(Collectors.toSet());
        Set<String> lotNumbers = receipts.stream().map(LotReceipt::lotNumber).collect(Collectors.toSet());
        Map<String, InventoryLotEntity> lotByKey = new HashMap<>();
        for (InventoryLotEntity lot : inventoryLotRepository.findAllForReceive(warehouseId, productIds, lotNumbers)) {
            lotByKey.put(lotKey(lot.getProductId(), lot.getLotNumber()), lot);
        }

        Map<String, InventoryLotEntity> lotByProduct = new LinkedHashMap<>();
        for (LotReceipt receipt : receipts) {
            InventoryLotEntity lot = lotByKey.get(lotKey(receipt.productId(), receipt.lotNumber()));
            if (!Objects.equals(lot.getExpiryDate(), receipt.expiryDate()))
                throw new LotExpiryMismatchException(
                        "Lot " + receipt.lotNumber() + " of product " + receipt.productId()
                                + " already exists with a different expiry date",
                        lotMismatchData(receipt, lot));
            lotByProduct.put(receipt.productId(), lot);
        }
        return lotByProduct;
    }

    private Pageable stableExpiryOrder(Pageable pageable) {
        Sort requested = pageable.getSort();
        if (requested.getOrderFor("expiryDate") == null) return pageable;

        Sort sort = Sort.by(requested.stream()
                .map(order -> order.getProperty().equals("expiryDate") ? order.nullsLast() : order)
                .toList());
        if (sort.getOrderFor("id") == null) sort = sort.and(Sort.by("id"));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    private static String lotKey(String productId, String lotNumber) {
        return productId + "|" + lotNumber;
    }

    private static Map<String, Object> lotMismatchData(LotReceipt receipt, InventoryLotEntity lot) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productId", receipt.productId());
        data.put("lotNumber", receipt.lotNumber());
        data.put("existingExpiryDate", lot.getExpiryDate());
        data.put("receivedExpiryDate", receipt.expiryDate());
        return data;
    }
}
