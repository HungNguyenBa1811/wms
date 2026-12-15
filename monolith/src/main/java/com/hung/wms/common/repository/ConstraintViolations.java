package com.hung.wms.common.repository;

import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;

/**
 * Reads what a {@code DataIntegrityViolationException} from a flush was about.
 * Used where an {@code existsBy...} check cannot close the race: two requests with the same code both pass the
 * check, the database unique key stops the second INSERT, and the service turns that into a 409.
 */
public final class ConstraintViolations {
    private ConstraintViolations() {
    }

    // Spring wraps Hibernate's ConstraintViolationException, so walk the cause chain
    public static boolean isUniqueViolation(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation)
                return violation.getKind() == ConstraintKind.UNIQUE;
        }
        return false;
    }
}
