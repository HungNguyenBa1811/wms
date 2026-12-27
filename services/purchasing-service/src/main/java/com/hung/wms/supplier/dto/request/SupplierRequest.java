package com.hung.wms.supplier.dto.request;

import com.hung.wms.common.validation.OnCreate;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SupplierRequest {
    @NotBlank(groups = OnCreate.class, message = "{name.required}")
    @Size(max = 255, message = "{name.tooLong}")
    private String name;

    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "{phone.invalid}")
    private String phone;

    @Email(message = "{email.invalid}")
    @Size(max = 255, message = "{email.tooLong}")
    private String email;

    @Size(max = 255, message = "{address.tooLong}")
    private String address;
}
