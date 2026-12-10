package com.hung.wms.stockmovement.config;

import com.hung.wms.common.config.ModelMapperCustomizer;
import com.hung.wms.stockmovement.dto.response.StockMovementResponse;
import com.hung.wms.stockmovement.entity.StockMovementEntity;
import org.modelmapper.ModelMapper;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(40)
public class StockMovementMappingConfig implements ModelMapperCustomizer {
    @Override
    public void customize(ModelMapper modelMapper) {
        modelMapper.typeMap(StockMovementEntity.class, StockMovementResponse.class)
                .addMappings(m -> {
                    m.map(src -> src.getProduct().getId(), StockMovementResponse::setProductId);
                    m.map(src -> src.getWarehouse().getId(), StockMovementResponse::setWarehouseId);
                    m.map(src -> src.getPerformedBy().getId(), StockMovementResponse::setPerformedBy);
                    m.map(src -> src.getLot().getId(), StockMovementResponse::setLotId);
                    m.map(src -> src.getLot().getLotNumber(), StockMovementResponse::setLotNumber);
                    m.map(src -> src.getLot().getExpiryDate(), StockMovementResponse::setExpiryDate);
                });
    }
}
