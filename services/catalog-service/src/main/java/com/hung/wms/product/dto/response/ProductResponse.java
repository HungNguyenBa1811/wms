package com.hung.wms.product.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductResponse {
    private String id, productCode, name, description, categoryId;
    private BigDecimal price;
    private LocalDateTime createdAt;
    private String createdBy;
}
