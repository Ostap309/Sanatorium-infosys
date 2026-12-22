package com.sanatorium.infosys.web.dto;

import com.sanatorium.infosys.model.Sex;
import com.sanatorium.infosys.validation.EmailRule;
import com.sanatorium.infosys.validation.FullName;
import com.sanatorium.infosys.validation.Phone;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

@Data
public class PatientRegistrationDto {

    @FullName
    private String fullName;

    @NotNull(message = "Укажите дату рождения")
    @Past(message = "Дата рождения должна быть в прошлом")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateOfBirth;

    @NotNull(message = "Укажите пол")
    private Sex sex;

    @Phone
    private String contactPhone;

    @NotBlank(message = "Укажите номер полиса")
    @Size(max = 50)
    private String insurancePolicy;

    @EmailRule
    private String email;

    @NotBlank(message = "Укажите пароль")
    @Size(min = 8, max = 100, message = "Пароль должен быть от 8 символов")
    private String password;
}
