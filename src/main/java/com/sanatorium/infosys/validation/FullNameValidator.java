package com.sanatorium.infosys.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class FullNameValidator implements ConstraintValidator<FullName, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        try {
            PatientRules.fullName(value);
            return true;
        } catch (IllegalArgumentException e) {
            ctx.disableDefaultConstraintViolation();
            ctx.buildConstraintViolationWithTemplate(e.getMessage()).addConstraintViolation();
            return false;
        }
    }
}

