package com.hung.wms.stockmovement.mapper;

import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

@Component
public class StockMovementCsvWriter {
    // Excel needs the byte order mark to read UTF-8
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> COLUMNS = List.of(
            "csv.date", "csv.warehouse", "csv.productId", "csv.lot",
            "csv.expiryDate", "csv.quantity", "csv.reason", "csv.createdBy");

    @Autowired
    private MessageSource messageSource;

    public String write(List<StockMovementEntity> movements) {
        StringBuilder csv = new StringBuilder(BYTE_ORDER_MARK);
        try (CSVPrinter printer = new CSVPrinter(csv, CSVFormat.DEFAULT.builder().setHeader(header()).get())) {
            for (StockMovementEntity movement : movements) {
                int sign = movement.getMovementType() == MovementType.OUT ? -1 : 1;
                printer.printRecord(
                        DATE_TIME.format(movement.getCreatedAt()),
                        asText(movement.getWarehouse().getWarehouseCode()),
                        asText(movement.getProductId()),
                        asText(movement.getLot().getLotNumber()),
                        movement.getLot().getExpiryDate(),
                        sign * movement.getQuantity(),
                        asText(movement.getReason()),
                        asText(movement.getCreatedBy()));
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return csv.toString();
    }

    private String[] header() {
        Locale locale = LocaleContextHolder.getLocale();
        return COLUMNS.stream().map(key -> messageSource.getMessage(key, null, locale)).toArray(String[]::new);
    }

    // A spreadsheet would run a value such as =HYPERLINK(...) as a formula
    private static String asText(String value) {
        return value != null && value.matches("(?s)[=+\\-@\\t\\r].*") ? "'" + value : value;
    }
}
