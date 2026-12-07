package com.sumpositive.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = ProjectKeyValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidProjectKey {

    String message() default "Project key must be 2 to 6 uppercase alphanumeric characters (e.g., INT, TKT)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}