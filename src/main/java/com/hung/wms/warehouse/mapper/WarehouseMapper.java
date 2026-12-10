package com.hung.wms.warehouse.mapper;

import com.hung.wms.warehouse.dto.request.WarehouseRequest;
import com.hung.wms.warehouse.dto.response.WarehouseResponse;
import com.hung.wms.warehouse.entity.WarehouseEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class WarehouseMapper {
    @Autowired
    private ModelMapper modelMapper;

    public WarehouseEntity toEntity(WarehouseRequest request) {
        return modelMapper.map(request, WarehouseEntity.class);
    }

    public WarehouseResponse toResponse(WarehouseEntity warehouse) {
        return modelMapper.map(warehouse, WarehouseResponse.class);
    }
}
