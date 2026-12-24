package com.hung.wms.common.repository;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;

public final class ConstraintViolations {
    private ConstraintViolations() {
    }

    public static boolean isUniqueViolation(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation)
                return violation.getKind() == ConstraintKind.UNIQUE;
        }
        return false;
    }
}
