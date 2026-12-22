package com.sanatorium.infosys.web.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import com.sanatorium.infosys.model.Role;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeCreateDtoValidationTest {

    private static final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    private EmployeeCreateDto valid() {
        EmployeeCreateDto dto = new EmployeeCreateDto();
        dto.setFullName("Сидоров Пётр");
        dto.setEmail("sidorov@sanatorium.ru");
        dto.setSpecialty("терапевт");
        dto.setRole(Role.DOCTOR);
        dto.setPassword("password123");
        return dto;
    }

    private List<String> messagesFor(EmployeeCreateDto dto, String field) {
        Set<ConstraintViolation<EmployeeCreateDto>> violations = validator.validate(dto);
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

    // пустое ФИО ловится валидатором @FullName через PatientRules — ровно одна ошибка
    @Test
    void blankFullName_singleViolationWithRulesMessage() {
        EmployeeCreateDto dto = valid();
        dto.setFullName("   ");
        assertEquals(List.of("Укажите ФИО"), messagesFor(dto, "fullName"));
    }

    // lowercase → текст из PatientRules, а не дефолт "Некорректное ФИО"
    @Test
    void lowercaseFullName_messageFromPatientRules() {
        EmployeeCreateDto dto = valid();
        dto.setFullName("сидоров пётр");
        assertEquals(
                List.of("ФИО должно содержать 2–3 слова, каждое с заглавной буквы; разрешены кириллица и латиница"),
                messagesFor(dto, "fullName"));
    }

    // email без точки → текст из PatientRules, а не дефолт "Некорректный адрес электронной почты"
    @Test
    void invalidEmail_messageFromPatientRules() {
        EmployeeCreateDto dto = valid();
        dto.setEmail("a@b");
        assertEquals(List.of("Некорректный email"), messagesFor(dto, "email"));
    }

    @Test
    void nullRole_error() {
        EmployeeCreateDto dto = valid();
        dto.setRole(null);
        assertEquals(List.of("Выберите роль"), messagesFor(dto, "role"));
    }

    @Test
    void longSpecialty_error() {
        EmployeeCreateDto dto = valid();
        dto.setSpecialty("х".repeat(101));
        assertEquals(List.of("Специализация — не более 100 символов"), messagesFor(dto, "specialty"));
    }

    // пустой пароль: срабатывают ОБЕ аннотации — @NotBlank и @Size(min=8)
    @Test
    void blankPassword_bothAnnotationsFire() {
        EmployeeCreateDto dto = valid();
        dto.setPassword("  ");
        assertEquals(
                List.of("Пароль должен быть от 8 символов", "Укажите пароль"),
                messagesFor(dto, "password"));
    }

    // короткий пароль: @NotBlank пропускает, @Size(min=8) ловит — одна ошибка
    @Test
    void shortPassword_singleSizeViolation() {
        EmployeeCreateDto dto = valid();
        dto.setPassword("123");
        assertEquals(
                List.of("Пароль должен быть от 8 символов"),
                messagesFor(dto, "password"));
    }
}
