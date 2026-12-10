package com.hung.wms.purchaseorder.dto.request;

import com.hung.wms.purchaseorder.validation.UniqueProductIds;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PurchaseOrderRequest {
    @NotBlank(message = "Supplier is required")
    private String supplierId;

    @NotBlank(message = "Warehouse is required")
    private String warehouseId;

    @NotEmpty(message = "Purchase order must have at least one item")
    @UniqueProductIds
    private List<@NotNull(message = "Item must not be null") @Valid PurchaseOrderItemRequest> items = new ArrayList<>();
}
