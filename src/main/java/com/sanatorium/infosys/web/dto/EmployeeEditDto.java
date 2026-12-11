package com.sanatorium.infosys.web.dto;

import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.validation.FullName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class EmployeeEditDto {

    @FullName
    private String fullName;

    // только для отображения!
    private String email;

    @Size(max = 100, message = "Специализация — не более 100 символов")
    private String specialty;

    @NotNull(message = "Выберите роль")
    private Role role;

    // Пустой пароль = оставить прежний; непустой — не короче 8 символов
    @Pattern(regexp = "^$|.{8,}", message = "Пароль должен быть от 8 символов")
    private String password;
}
