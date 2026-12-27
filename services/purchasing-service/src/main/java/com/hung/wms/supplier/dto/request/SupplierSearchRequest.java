package com.hung.wms.supplier.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SupplierSearchRequest {
    private String search, name, phone, email, address;
}
