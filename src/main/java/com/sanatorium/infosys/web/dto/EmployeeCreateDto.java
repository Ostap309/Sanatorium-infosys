package com.sanatorium.infosys.web.dto;

import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.validation.EmailRule;
import com.sanatorium.infosys.validation.FullName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EmployeeCreateDto {

    @FullName
    private String fullName;

    @EmailRule
    private String email;

    @Size(max = 100, message = "Специализация — не более 100 символов")
    private String specialty;

    @NotNull(message = "Выберите роль")
    private Role role;

    @NotBlank(message = "Укажите пароль")
    @Size(min = 8, max = 100, message = "Пароль должен быть от 8 символов")
    private String password;
}

