package com.sanatorium.infosys.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class EmailRuleValidator implements ConstraintValidator<EmailRule, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        try {
            PatientRules.email(value);
            return true;
        } catch (IllegalArgumentException e) {
            ctx.disableDefaultConstraintViolation();
            ctx.buildConstraintViolationWithTemplate(e.getMessage()).addConstraintViolation();
            return false;
        }
    }
}

