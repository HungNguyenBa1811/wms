package com.hung.wms.purchaseorder.dto.request;

import com.hung.wms.purchaseorder.validation.UniqueProductIds;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReceivePurchaseOrderRequest {
    @NotEmpty(message = "{receiveItems.required}")
    @UniqueProductIds(message = "{receiveItems.duplicateProduct}")
    private List<@NotNull(message = "{item.required}") @Valid ReceiveItemRequest> items = new ArrayList<>();
}
