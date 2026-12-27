package com.hung.wms.category.dto.request;

import com.hung.wms.common.validation.OnCreate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CategoryRequest {
    @NotBlank(groups = OnCreate.class, message = "{name.required}")
    @Size(max = 255, message = "{name.tooLong}")
    private String name;

    @Size(max = 255, message = "{description.tooLong}")
    private String description;
}
