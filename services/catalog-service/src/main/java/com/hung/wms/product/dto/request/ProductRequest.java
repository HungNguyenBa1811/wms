package com.hung.wms.product.dto.request;

import com.hung.wms.common.validation.OnCreate;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductRequest {
    @NotBlank(groups = OnCreate.class, message = "{productCode.required}")
    @Size(max = 255, message = "{productCode.tooLong}")
    private String productCode;

    @NotBlank(groups = OnCreate.class, message = "{name.required}")
    @Size(max = 255, message = "{name.tooLong}")
    private String name;

    @Size(max = 255, message = "{description.tooLong}")
    private String description;

    @NotBlank(groups = OnCreate.class, message = "{category.required}")
    private String categoryId;

    @NotNull(groups = OnCreate.class, message = "{price.required}")
    @DecimalMin(value = "0", inclusive = false, message = "{price.notPositive}")
    @Digits(integer = 13, fraction = 2, message = "{price.tooManyDigits}")
    private BigDecimal price;
}
