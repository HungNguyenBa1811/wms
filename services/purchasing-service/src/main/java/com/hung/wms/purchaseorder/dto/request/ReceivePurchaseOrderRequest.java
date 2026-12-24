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
    @NotEmpty(message = "Receive must list the lot of every item")
    @UniqueProductIds(message = "Each product can appear only once when receiving")
    private List<@NotNull(message = "Item must not be null") @Valid ReceiveItemRequest> items = new ArrayList<>();
}
