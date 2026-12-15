package com.hung.wms.inventory.service.impl;

import com.hung.wms.common.dto.response.PageResponse;
import com.hung.wms.common.exception.InvalidStateException;
import com.hung.wms.inventory.dto.request.InventoryLotSearchRequest;
import com.hung.wms.inventory.dto.request.InventorySearchRequest;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import com.hung.wms.inventory.mapper.InventoryMapper;
import com.hung.wms.inventory.repository.InventoryLotRepository;
import com.hung.wms.inventory.repository.InventoryRepository;
import com.hung.wms.inventory.repository.specification.InventoryLotSpecification;
import com.hung.wms.inventory.repository.specification.InventorySpecification;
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
        Page<InventoryEntity> inventoryEntityPage = inventoryRepository
                .findAll(InventorySpecification.search(request), pageable);
        return new PageResponse<>(inventoryEntityPage.map(inventoryMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryLotResponse> findAllLots(InventoryLotSearchRequest request, Pageable pageable) {
        Page<InventoryLotEntity> lotPage = inventoryLotRepository
                .findAll(InventoryLotSpecification.search(request), expiryNullsLast(pageable));
        return new PageResponse<>(lotPage.map(inventoryMapper::toLotResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStockForProduct(String productId) {
        return inventoryRepository.existsByProduct_IdAndQuantityGreaterThan(productId, 0);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStockForWarehouse(String warehouseId) {
        return inventoryRepository.existsByWarehouse_IdAndQuantityGreaterThan(warehouseId, 0);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<String, InventoryLotEntity> receive(String warehouseId, List<LotReceipt> receipts) {
        // 1. Totals first: the inventory row of (warehouse, product) is locked here until commit, so two receives of
        // the same product into the same warehouse are serialized before they touch its lots (no lot deadlock)
        Map<String, Integer> quantityByProduct = receipts.stream()
                .collect(Collectors.toMap(LotReceipt::productId, LotReceipt::quantity, Integer::sum));
        inventoryRepository.addQuantities(warehouseId, quantityByProduct);

        // 2. Lots: same upsert idea, an existing lot only gets its quantity increased
        inventoryLotRepository.addLotQuantities(warehouseId, receipts);

        // 3. Read the lots back and check the expiry date: a lot number already in stock with another expiry date
        // is a data entry mistake (one lot has one expiry date). Throwing rolls back the whole receive
        Set<String> productIds = receipts.stream().map(LotReceipt::productId).collect(Collectors.toSet());
        Set<String> lotNumbers = receipts.stream().map(LotReceipt::lotNumber).collect(Collectors.toSet());
        Map<String, InventoryLotEntity> lotByKey = new HashMap<>();
        for (InventoryLotEntity lot : inventoryLotRepository.findAllForReceiveForUpdate(warehouseId, productIds, lotNumbers)) {
            lotByKey.put(lotKey(lot.getProduct().getId(), lot.getLotNumber()), lot);
        }

        Map<String, InventoryLotEntity> lotByProduct = new LinkedHashMap<>();
        for (LotReceipt receipt : receipts) {
            InventoryLotEntity lot = lotByKey.get(lotKey(receipt.productId(), receipt.lotNumber()));
            if (!Objects.equals(lot.getExpiryDate(), receipt.expiryDate()))
                throw new InvalidStateException(
                        "Lot " + receipt.lotNumber() + " of product " + receipt.productId()
                                + " already exists with a different expiry date",
                        lotMismatchData(receipt, lot));
            lotByProduct.put(receipt.productId(), lot);
        }
        return lotByProduct;
    }

    // FEFO: ascending expiry date should list lots without expiry last, but MySQL puts NULL first in ASC
    private Pageable expiryNullsLast(Pageable pageable) {
        Sort sort = Sort.by(pageable.getSort().stream()
                .map(order -> order.getProperty().equals("expiryDate") ? order.nullsLast() : order)
                .toList());
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sort);
    }

    private static String lotKey(String productId, String lotNumber) {
        return productId + "|" + lotNumber;
    }

    // ErrorResponse.data of the 409: the client sees both dates without parsing the message
    private static Map<String, Object> lotMismatchData(LotReceipt receipt, InventoryLotEntity lot) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productId", receipt.productId());
        data.put("lotNumber", receipt.lotNumber());
        data.put("existingExpiryDate", lot.getExpiryDate());
        data.put("receivedExpiryDate", receipt.expiryDate());
        return data;
    }
}
