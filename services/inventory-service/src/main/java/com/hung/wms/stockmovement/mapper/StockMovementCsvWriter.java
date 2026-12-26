package com.hung.wms.stockmovement.mapper;

import com.hung.wms.stockmovement.entity.StockMovementEntity;
import com.hung.wms.stockmovement.enums.MovementType;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Component;

@Component
public class StockMovementCsvWriter {
    // Excel needs the byte order mark to read UTF-8
    private static final String BYTE_ORDER_MARK = "\uFEFF";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final CSVFormat FORMAT = CSVFormat.DEFAULT.builder()
            .setHeader("Date", "Warehouse", "Product ID", "Lot", "Expiry date", "Quantity", "Reason", "By")
            .get();

    public String write(List<StockMovementEntity> movements) {
        StringBuilder csv = new StringBuilder(BYTE_ORDER_MARK);
        try (CSVPrinter printer = new CSVPrinter(csv, FORMAT)) {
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

    // A spreadsheet would run a value such as =HYPERLINK(...) as a formula
    private static String asText(String value) {
        return value != null && value.matches("(?s)[=+\\-@\\t\\r].*") ? "'" + value : value;
    }
}
