package com.hung.wms.supplier.mapper;

import com.hung.wms.supplier.dto.request.SupplierRequest;
import com.hung.wms.supplier.dto.response.SupplierResponse;
import com.hung.wms.supplier.entity.SupplierEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class SupplierMapper {
    @Autowired
    private ModelMapper modelMapper;

    public SupplierEntity toEntity(SupplierRequest request) {
        return modelMapper.map(request, SupplierEntity.class);
    }

    public SupplierResponse toResponse(SupplierEntity supplier) {
        return modelMapper.map(supplier, SupplierResponse.class);
    }
}
