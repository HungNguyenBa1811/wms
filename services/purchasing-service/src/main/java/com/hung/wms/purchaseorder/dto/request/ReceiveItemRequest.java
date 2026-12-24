package com.hung.wms.purchaseorder.dto.request;

import com.hung.wms.purchaseorder.validation.HasProductId;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReceiveItemRequest implements HasProductId {
    @NotBlank(message = "Product is required")
    private String productId;

    @NotBlank(message = "Lot number is required")
    @Size(max = 100, message = "Lot number must be at most 100 characters")
    private String lotNumber;

    @FutureOrPresent(message = "Expiry date must not be in the past")
    private LocalDate expiryDate;
}
