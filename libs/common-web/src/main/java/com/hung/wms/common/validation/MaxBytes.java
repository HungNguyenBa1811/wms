package com.hung.wms.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Maximum length in UTF-8 bytes. BCrypt accepts 72 bytes, while @Size counts characters. */
@Documented
@Constraint(validatedBy = MaxBytesValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxBytes {
    int value();

    String message() default "{maxBytes.exceeded}";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
