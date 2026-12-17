package com.hung.wms;

import com.hung.wms.purchaseorder.dto.request.PurchaseOrderRequest;
import com.hung.wms.purchaseorder.dto.response.PurchaseOrderResponse;
import com.hung.wms.purchaseorder.entity.PurchaseOrderEntity;
import com.hung.wms.purchaseorder.entity.PurchaseOrderItemEntity;
import com.hung.wms.purchaseorder.mapper.PurchaseOrderMapper;
import com.hung.wms.supplier.entity.SupplierEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class MappingConfigurationTest {
    @Autowired
    private PurchaseOrderMapper purchaseOrderMapper;

    @Test
    void purchaseOrderMappingLeavesRelationsToTheServiceAndPreservesResponseIdsAndItems() {
        PurchaseOrderRequest request = new PurchaseOrderRequest();
        request.setSupplierId("supplier-1");
        request.setWarehouseId("warehouse-1");
        PurchaseOrderEntity mapped = purchaseOrderMapper.toEntity(request);
        assertThat(mapped.getSupplier()).isNull();
        assertThat(mapped.getWarehouseId()).isEqualTo("warehouse-1");
        assertThat(mapped.getPurchaseOrderItems()).isEmpty();

        SupplierEntity supplier = new SupplierEntity();
        supplier.setId("supplier-1");
        PurchaseOrderItemEntity item = new PurchaseOrderItemEntity();
        item.setProductId("product-1");
        item.setQuantity(5);
        mapped.setSupplier(supplier);
        mapped.getPurchaseOrderItems().add(item);

        PurchaseOrderResponse response = purchaseOrderMapper.toResponse(mapped);
        assertThat(response.getSupplierId()).isEqualTo("supplier-1");
        assertThat(response.getWarehouseId()).isEqualTo("warehouse-1");
        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).getProductId()).isEqualTo("product-1");
        assertThat(response.getItems().get(0).getQuantity()).isEqualTo(5);
    }
}
