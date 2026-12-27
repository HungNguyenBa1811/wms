package com.hung.wms.common.repository.specification;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;
import java.time.LocalDate;
import org.springframework.data.jpa.domain.Specification;

/** A null or blank value means no filter. */
public final class SpecificationUtils {
    private SpecificationUtils() {
    }

    public static <T> Specification<T> notDeleted() {
        return (root, query, cb) -> cb.isFalse(root.get("isDeleted"));
    }

    public static <T> Specification<T> contains(String field, String value) {
        if (isBlank(value)) return Specification.unrestricted();
        return (root, query, cb) -> cb.like(path(root, field), LikePattern.contains(value), LikePattern.ESCAPE);
    }

    public static <T> Specification<T> startsWith(String field, String value) {
        if (isBlank(value)) return Specification.unrestricted();
        return (root, query, cb) -> cb.like(path(root, field), LikePattern.startsWith(value), LikePattern.ESCAPE);
    }

    public static <T> Specification<T> equal(String field, Object value) {
        if (value == null || (value instanceof String text && text.isBlank())) return Specification.unrestricted();
        return (root, query, cb) -> cb.equal(path(root, field), value);
    }

    public static <T, Y extends Comparable<? super Y>> Specification<T> range(String field, Y from, Y to) {
        Specification<T> lower = from == null
                ? Specification.unrestricted()
                : (root, query, cb) -> cb.greaterThanOrEqualTo(path(root, field), from);
        Specification<T> upper = to == null
                ? Specification.unrestricted()
                : (root, query, cb) -> cb.lessThanOrEqualTo(path(root, field), to);
        return Specification.allOf(lower, upper);
    }

    public static <T, Y extends Comparable<? super Y>> Specification<T> lessThan(String field, Y value) {
        if (value == null) return Specification.unrestricted();
        return (root, query, cb) -> cb.lessThan(path(root, field), value);
    }

    /** Both days are included. */
    public static <T> Specification<T> betweenDays(String field, LocalDate from, LocalDate to) {
        return Specification.allOf(
                range(field, from == null ? null : from.atStartOfDay(), null),
                lessThan(field, to == null ? null : to.plusDays(1).atStartOfDay()));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static <Y> Path<Y> path(Root<?> root, String field) {
        Path<?> path = root;
        for (String part : field.split("[.]")) {
            path = path.get(part);
        }
        @SuppressWarnings("unchecked")
        Path<Y> typed = (Path<Y>) path;
        return typed;
    }
}
