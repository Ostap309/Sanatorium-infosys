package com.sanatorium.infosys.web.dto;

import com.sanatorium.infosys.model.Sex;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class PatientRegistrationDto {

    @NotBlank(message = "Укажите ФИО")
    @Size(max = 100, message = "Не более 100 символов")
    @Pattern(
            regexp = "^(?:[А-ЯЁ][а-яё]+|[A-Z][a-z]+)(?:[-'][А-ЯЁ][а-яё]+|[-'][A-Z][a-z]+)*(\\s(?:[А-ЯЁ][а-яё]+|[A-Z][a-z]+)(?:[-'][А-ЯЁ][а-яё]+|[-'][A-Z][a-z]+)*){1,2}$",
            message = "ФИО должно содержать 2–3 слова (Фамилия Имя [Отчество]), каждое слово с заглавной буквы; разрешены кириллица и латиница"
    )
    private String fullName;

    @NotNull(message = "Укажите дату рождения")
    @Past(message = "Дата рождения должна быть в прошлом")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateOfBirth;

    private Sex sex;

    @NotBlank(message = "Укажите телефон")
    @Pattern(
            regexp = "^\\+?[0-9\\-\\s()]{7,20}$",
            message = "Некорректный телефон"
    )
    private String contactPhone;

    @NotBlank(message = "Укажите номер полиса")
    @Size(max = 50)
    private String insurancePolicy;

    @NotBlank(message = "Укажите email")
    @Email(message = "Некорректный email")
    private String email;

    @NotBlank(message = "Укажите пароль")
    @Size(min = 8, max = 100, message = "Пароль должен быть от 8 символов")
    private String password;
}
