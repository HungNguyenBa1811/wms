package com.hung.wms.product.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductSearchRequest {
    private String search, name, productCode, categoryId;

    @PositiveOrZero(message = "priceFrom must be greater than or equal to 0")
    private BigDecimal priceFrom;

    @PositiveOrZero(message = "priceTo must be greater than or equal to 0")
    private BigDecimal priceTo;

    @AssertTrue(message = "priceFrom must be less than or equal to priceTo")
    public boolean isPriceRange() {
        return priceFrom == null || priceTo == null || priceFrom.compareTo(priceTo) <= 0;
    }
}
