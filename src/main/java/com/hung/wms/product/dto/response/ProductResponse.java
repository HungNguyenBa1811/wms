package com.hung.wms.product.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductResponse {
    private String id, productCode, name, description, categoryId;
    private BigDecimal price;
    private LocalDate importedAt, expiryDate;
    private LocalDateTime createdAt;
    // Username of the logged-in user who created the row (JPA auditing), null if created without login
    private String createdBy;
}
