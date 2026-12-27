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

    @PositiveOrZero(message = "{priceFrom.negative}")
    private BigDecimal priceFrom;

    @PositiveOrZero(message = "{priceTo.negative}")
    private BigDecimal priceTo;

    @AssertTrue(message = "{priceRange.invalid}")
    public boolean isPriceRange() {
        return priceFrom == null || priceTo == null || priceFrom.compareTo(priceTo) <= 0;
    }
}
