package com.hung.wms.common.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

@Getter
@Setter
public class DateRangeRequest {
    private static final int MAX_DAYS = 366;

    @NotNull(message = "{dateFrom.required}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @NotNull(message = "{dateTo.required}")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    @AssertTrue(message = "{dateRange.invalid}")
    public boolean isRangeValid() {
        return from == null || to == null || (!from.isAfter(to) && to.isBefore(from.plusDays(MAX_DAYS)));
    }
}
