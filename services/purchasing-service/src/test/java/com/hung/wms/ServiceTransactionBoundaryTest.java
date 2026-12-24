package com.hung.wms;

import com.hung.wms.supplier.service.SupplierLookupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.IllegalTransactionStateException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class ServiceTransactionBoundaryTest {
    @Autowired
    private SupplierLookupService supplierLookupService;

    @Test
    void supplierShareLockCannotBeAcquiredOutsideTheCallingTransaction() {
        assertThatThrownBy(() -> supplierLookupService.findActiveByIdForShare("supplier-1"))
                .isInstanceOf(IllegalTransactionStateException.class);
    }
}
