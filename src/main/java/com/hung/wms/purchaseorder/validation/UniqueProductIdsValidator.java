package com.hung.wms.purchaseorder.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UniqueProductIdsValidator implements ConstraintValidator<UniqueProductIds, List<? extends HasProductId>> {
    @Override
    public boolean isValid(List<? extends HasProductId> items, ConstraintValidatorContext context) {
        if (items == null)
            return true;
        Set<String> seen = new HashSet<>();
        for (HasProductId item : items) {
            if (item == null || item.getProductId() == null || item.getProductId().isBlank())
                continue;
            if (!seen.add(item.getProductId()))
                return false;
        }
        return true;
    }
}
