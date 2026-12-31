package com.hung.wms.inventory.repository.custom;

import com.hung.wms.inventory.dto.internal.LotReceipt;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.AuditorAware;

public class InventoryLotRepositoryCustomImpl implements InventoryLotRepositoryCustom {
    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private AuditorAware<String> auditorAware;

    // A new lot has no row to lock, so the unique key serializes concurrent receipts.
    // Native SQL skips JPA auditing and @GeneratedValue: set id and audit columns here
    @Override
    public void addLotQuantities(String warehouseId, List<LotReceipt> receipts) {
        if (receipts.isEmpty()) return;
        // Same lock order in every transaction
        List<LotReceipt> sorted = receipts.stream()
                .sorted(Comparator.comparing(LotReceipt::productId).thenComparing(LotReceipt::lotNumber))
                .toList();

        List<String> rows = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            rows.add("(:id" + i + ", :warehouseId, :productId" + i + ", :lotNumber" + i + ", :expiryDate" + i
                    + ", :quantity" + i + ", :now, :auditor, :now, :auditor)");
        }
        String sql = "INSERT INTO inventory (id, warehouse_id, product_id, lot_number, expiry_date, quantity,"
                + " created_at, created_by, updated_at, updated_by) VALUES "
                + String.join(", ", rows)
                + " AS incoming ON DUPLICATE KEY UPDATE"
                + " quantity = inventory.quantity + incoming.quantity,"
                + " updated_at = incoming.updated_at, updated_by = incoming.updated_by";

        Query query = entityManager.createNativeQuery(sql);
        query.setParameter("warehouseId", warehouseId);
        query.setParameter("now", LocalDateTime.now());
        query.setParameter("auditor", auditorAware.getCurrentAuditor().orElse(null));
        for (int i = 0; i < sorted.size(); i++) {
            LotReceipt receipt = sorted.get(i);
            query.setParameter("id" + i, UUID.randomUUID().toString());
            query.setParameter("productId" + i, receipt.productId());
            query.setParameter("lotNumber" + i, receipt.lotNumber());
            query.setParameter("expiryDate" + i, receipt.expiryDate());
            query.setParameter("quantity" + i, receipt.quantity());
        }
        query.executeUpdate();
    }
}
