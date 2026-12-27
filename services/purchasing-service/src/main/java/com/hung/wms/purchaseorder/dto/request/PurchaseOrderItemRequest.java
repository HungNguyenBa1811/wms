package com.hung.wms.purchaseorder.dto.request;

import com.hung.wms.purchaseorder.validation.HasProductId;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PurchaseOrderItemRequest implements HasProductId {
    @NotBlank(message = "{product.required}")
    private String productId;

    @NotNull(message = "{quantity.required}")
    @Positive(message = "{quantity.notPositive}")
    private Integer quantity;

    @NotNull(message = "{unitCost.required}")
    @PositiveOrZero(message = "{unitCost.negative}")
    @Digits(integer = 13, fraction = 2, message = "{unitCost.tooManyDigits}")
    private BigDecimal unitCost;
}
