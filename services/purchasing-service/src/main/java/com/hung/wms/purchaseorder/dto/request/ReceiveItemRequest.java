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
    @NotBlank(message = "{product.required}")
    private String productId;

    @NotBlank(message = "{lotNumber.required}")
    @Size(max = 100, message = "{lotNumber.tooLong}")
    private String lotNumber;

    @FutureOrPresent(message = "{expiryDate.past}")
    private LocalDate expiryDate;
}
