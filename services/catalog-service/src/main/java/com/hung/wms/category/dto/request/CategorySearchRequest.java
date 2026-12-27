package com.hung.wms.category.dto.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategorySearchRequest {
    private String search, name, description;
}
