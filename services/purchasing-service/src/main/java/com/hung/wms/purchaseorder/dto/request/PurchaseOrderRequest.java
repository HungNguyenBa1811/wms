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
    @NotBlank(message = "{supplier.required}")
    private String supplierId;

    @NotBlank(message = "{warehouse.required}")
    private String warehouseId;

    @NotEmpty(message = "{orderItems.required}")
    @UniqueProductIds
    private List<@NotNull(message = "{item.required}") @Valid PurchaseOrderItemRequest> items = new ArrayList<>();
}
