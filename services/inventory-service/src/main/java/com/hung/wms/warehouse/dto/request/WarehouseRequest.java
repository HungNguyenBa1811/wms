package com.hung.wms.warehouse.dto.request;

import com.hung.wms.common.validation.OnCreate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class WarehouseRequest {
    @NotBlank(groups = OnCreate.class, message = "{warehouseCode.required}")
    @Size(max = 255, message = "{warehouseCode.tooLong}")
    private String warehouseCode;

    @NotBlank(groups = OnCreate.class, message = "{name.required}")
    @Size(max = 255, message = "{name.tooLong}")
    private String name;

    @NotBlank(groups = OnCreate.class, message = "{location.required}")
    @Size(max = 255, message = "{location.tooLong}")
    private String location;
}
