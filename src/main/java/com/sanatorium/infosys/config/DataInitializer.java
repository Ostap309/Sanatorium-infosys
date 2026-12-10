package com.sanatorium.infosys.config;

import com.sanatorium.infosys.model.*;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

@Configuration
@RequiredArgsConstructor
public class DataInitializer {

    private final EmployeeRepository employeeRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder encoder;

    @Bean
    ApplicationRunner seedData() {
        return args -> {
            if (employeeRepository.count() > 0 || patientRepository.count() > 0) {
                return; // база уже заполнена — не дублируем
            }
            createAdmin();
            createRegistrar();
            createDoctors();
            createPatients();
        };
    }

    private void createAdmin() {
        save("Администратор ССК", "Администрирование", "admin@sanatorium.local", Role.ADMINISTRATOR, "admin123");
    }

    private void createRegistrar() {
        save("Смирнова Анна Петровна", "Регистратура", "registrar@sanatorium.local", Role.REGISTRAR, "registrar123");
    }

    private void createDoctors() {
        save("Иванов Сергей Михайлович", "Терапевт", "ivanov@sanatorium.local", Role.DOCTOR, "doctor123");
        save("Кузнецова Елена Владимировна", "Физиотерапевт", "kuznetsova@sanatorium.local", Role.DOCTOR, "doctor123");
    }

    private void createPatients() {
        String[] surnames = {"Петров", "Соколова", "Волков", "Орлова", "Морозов", "Зайцева",
                "Егоров", "Павлова", "Козлов", "Никитина", "Лебедев", "Семёнова"};
        String[] names = {"Иван", "Мария", "Алексей", "Ольга", "Дмитрий", "Анна",
                "Николай", "Елена", "Пётр", "Татьяна", "Андрей", "Ирина"};
        for (int i = 0; i < 12; i++) {
            Patient p = new Patient();
            p.setFullName(surnames[i] + " " + names[i]);
            p.setDateOfBirth(LocalDate.of(1960 + i, (i % 12) + 1, (i % 27) + 1));
            p.setSex(i % 2 == 0 ? Sex.M : Sex.F);
            p.setContactPhone("+7 (900) 100-1" + String.format("%02d", i));
            p.setInsurancePolicy("POL-" + String.format("%06d", 100000 + i));
            p.setEmail("patient" + (i + 1) + "@mail.ru");
            p.setPassword(encoder.encode("patient123"));
            MedicalHistory history = new MedicalHistory();
            history.setPatient(p);
            p.setMedicalHistory(history);

            patientRepository.save(p);
        }
    }

    private void save(String fullName, String specialty, String email, Role role, String rawPassword) {
        Employee e = new Employee();
        e.setFullName(fullName);
        e.setSpecialty(specialty);
        e.setEmail(email);
        e.setRole(role);
        e.setPassword(encoder.encode(rawPassword));
        employeeRepository.save(e);
    }
}

