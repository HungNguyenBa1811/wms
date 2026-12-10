package com.hung.wms.inventory.mapper;

import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class InventoryMapper {
    @Autowired
    private ModelMapper modelMapper;

    public InventoryResponse toResponse(InventoryEntity inventory) {
        return modelMapper.map(inventory, InventoryResponse.class);
    }

    public InventoryLotResponse toLotResponse(InventoryLotEntity lot) {
        return modelMapper.map(lot, InventoryLotResponse.class);
    }
}
