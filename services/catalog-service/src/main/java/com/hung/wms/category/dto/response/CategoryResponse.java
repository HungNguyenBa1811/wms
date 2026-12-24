package com.hung.wms.category.dto.response;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryResponse {
    private String id, name, description;
    private LocalDateTime createdAt;
    private String createdBy;
}
