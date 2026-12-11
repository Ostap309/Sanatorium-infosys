package com.sanatorium.infosys.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EmailRuleValidator.class)
public @interface EmailRule {
    String message() default "Некорректный адрес электронной почты";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}