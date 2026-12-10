package com.hung.wms.inventory.repository.custom;

import com.hung.wms.inventory.service.LotReceipt;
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

// Found by Spring Data through the "Impl" suffix, no annotation needed
public class InventoryLotRepositoryCustomImpl implements InventoryLotRepositoryCustom {
    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private AuditorAware<String> auditorAware;

    // Same reasoning as InventoryRepositoryCustomImpl.addQuantities: a lot that does not exist yet cannot be locked
    // with SELECT ... FOR UPDATE, so MySQL's unique key (uk_inventory_lot_warehouse_product_lot) decides: the first
    // transaction inserts the lot, a second one receiving the same lot waits for its lock and then adds to it.
    // expiry_date is not in the UPDATE part: an existing lot keeps the expiry date it was created with.
    // Native SQL: id and audit columns are set here because JPA auditing / @GeneratedValue do not run.
    @Override
    public void addLotQuantities(String warehouseId, List<LotReceipt> receipts) {
        if (receipts.isEmpty()) return;
        // Same lock order in every transaction (product id, then lot number), so two receives cannot deadlock
        List<LotReceipt> sorted = receipts.stream()
                .sorted(Comparator.comparing(LotReceipt::productId).thenComparing(LotReceipt::lotNumber))
                .toList();

        List<String> rows = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            rows.add("(:id" + i + ", :warehouseId, :productId" + i + ", :lotNumber" + i + ", :expiryDate" + i
                    + ", :quantity" + i + ", :now, :auditor, :now, :auditor)");
        }
        String sql = "INSERT INTO inventory_lots (id, warehouse_id, product_id, lot_number, expiry_date, quantity,"
                + " created_at, created_by, updated_at, updated_by) VALUES "
                + String.join(", ", rows)
                + " AS incoming ON DUPLICATE KEY UPDATE"
                + " quantity = inventory_lots.quantity + incoming.quantity,"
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
