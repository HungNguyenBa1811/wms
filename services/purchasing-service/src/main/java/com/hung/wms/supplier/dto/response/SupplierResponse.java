package com.hung.wms.supplier.dto.response;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SupplierResponse {
    private String id, name, phone, email, address;
    private LocalDateTime createdAt;
    private String createdBy;
}
