package com.hung.wms.inventory.config;

import com.hung.wms.common.config.ModelMapperCustomizer;
import com.hung.wms.inventory.dto.response.InventoryLotResponse;
import com.hung.wms.inventory.dto.response.InventoryResponse;
import com.hung.wms.inventory.entity.InventoryEntity;
import com.hung.wms.inventory.entity.InventoryLotEntity;
import org.modelmapper.ModelMapper;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(30)
public class InventoryMappingConfig implements ModelMapperCustomizer {
    @Override
    public void customize(ModelMapper modelMapper) {
        modelMapper.typeMap(InventoryEntity.class, InventoryResponse.class)
                .addMappings(m -> {
                    m.map(src -> src.getWarehouse().getId(), InventoryResponse::setWarehouseId);
                    m.map(src -> src.getProduct().getId(), InventoryResponse::setProductId);
                });
        modelMapper.typeMap(InventoryLotEntity.class, InventoryLotResponse.class)
                .addMappings(m -> {
                    m.map(src -> src.getWarehouse().getId(), InventoryLotResponse::setWarehouseId);
                    m.map(src -> src.getProduct().getId(), InventoryLotResponse::setProductId);
                });
    }
}
