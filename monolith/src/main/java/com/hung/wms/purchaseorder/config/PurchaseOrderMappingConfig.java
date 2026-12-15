package com.hung.wms.purchaseorder.config;

import com.hung.wms.common.config.ModelMapperCustomizer;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.request.PurchaseOrderItemRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderItemResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import org.modelmapper.ModelMapper;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(20)
public class PurchaseOrderMappingConfig implements ModelMapperCustomizer {
    @Override
    public void customize(ModelMapper modelMapper) {
        // supplierId / warehouseId / productId are resolved to managed entities in the service
        modelMapper.typeMap(PurchaseOrderRequest.class, PurchaseOrderEntity.class)
                .addMappings(m -> {
                    m.skip(PurchaseOrderEntity::setSupplier);
                    m.skip(PurchaseOrderEntity::setWarehouse);
                    m.skip(PurchaseOrderEntity::setPurchaseOrderItems);
                });
        modelMapper.typeMap(PurchaseOrderItemRequest.class, PurchaseOrderItemEntity.class)
                .addMappings(m -> {
                    m.skip(PurchaseOrderItemEntity::setProduct);
                    m.skip(PurchaseOrderItemEntity::setPurchaseOrder);
                });

        // items are mapped one by one in PurchaseOrderMapper
        modelMapper.typeMap(PurchaseOrderEntity.class, PurchaseOrderResponse.class)
                .addMappings(m -> {
                    m.map(src -> src.getSupplier().getId(), PurchaseOrderResponse::setSupplierId);
                    m.map(src -> src.getWarehouse().getId(), PurchaseOrderResponse::setWarehouseId);
                    m.skip(PurchaseOrderResponse::setItems);
                    m.skip(PurchaseOrderResponse::setReceivedBy);
                });
        modelMapper.typeMap(PurchaseOrderItemEntity.class, PurchaseOrderItemResponse.class)
                .addMapping(src -> src.getProduct().getId(), PurchaseOrderItemResponse::setProductId);
    }
}
