package com.sanatorium.infosys.web.dto;

import com.sanatorium.infosys.model.Sex;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PatientRegistrationDtoValidationTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private PatientRegistrationDto valid() {
        PatientRegistrationDto dto = new PatientRegistrationDto();
        dto.setFullName("Иванов Иван");
        dto.setDateOfBirth(LocalDate.now().minusYears(30));
        dto.setSex(Sex.M);
        dto.setContactPhone("+7 (900) 100-10-10");
        dto.setInsurancePolicy("POL-100000");
        dto.setEmail("ivanov@mail.ru");
        dto.setPassword("password123");
        return dto;
    }

    private List<String> messagesFor(PatientRegistrationDto dto, String field) {
        Set<ConstraintViolation<PatientRegistrationDto>> violations = validator.validate(dto);
        return violations.stream()
                .filter(v -> v.getPropertyPath().toString().equals(field))
                .map(ConstraintViolation::getMessage)
                .sorted()
                .toList();
    }

    @Test
    void validDto_noViolations() {
        assertTrue(validator.validate(valid()).isEmpty());
    }

    // наш баг №2: пол не выбран → обязательная ошибка, никакого неявного женского
    @Test
    void nullSex_requiredError() {
        PatientRegistrationDto dto = valid();
        dto.setSex(null);
        assertEquals(List.of("Укажите пол"), messagesFor(dto, "sex"));
    }

    @Test
    void nullDateOfBirth_requiredError() {
        PatientRegistrationDto dto = valid();
        dto.setDateOfBirth(null);
        assertEquals(List.of("Укажите дату рождения"), messagesFor(dto, "dateOfBirth"));
    }

    @Test
    void futureDateOfBirth_pastViolation() {
        PatientRegistrationDto dto = valid();
        dto.setDateOfBirth(LocalDate.now().plusDays(1));
        assertEquals(List.of("Дата рождения должна быть в прошлом"), messagesFor(dto, "dateOfBirth"));
    }

    @Test
    void lowercaseFullName_messageFromPatientRules() {
        PatientRegistrationDto dto = valid();
        dto.setFullName("иванов иван");
        assertEquals(
                List.of("ФИО должно содержать 2–3 слова, каждое с заглавной буквы; разрешены кириллица и латиница"),
                messagesFor(dto, "fullName"));
    }
}
