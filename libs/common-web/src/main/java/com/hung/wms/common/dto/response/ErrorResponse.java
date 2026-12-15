package com.hung.wms.common.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ErrorResponse {
    private LocalDateTime timestamp = LocalDateTime.now();
    private int status;
    private String error;
    private String message;
    private String path;
    private List<String> detail = new ArrayList<>();

    // Extra data from AppException (e.g. current status of a purchase order), omitted from the JSON when null
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Object data;
}
