package com.sanatorium.infosys.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PhoneValidator implements ConstraintValidator<Phone, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        try {
            PatientRules.phone(value);
            return true;
        } catch (IllegalArgumentException e) {
            ctx.disableDefaultConstraintViolation();
            ctx.buildConstraintViolationWithTemplate(e.getMessage()).addConstraintViolation();
            return false;
        }
    }
}
