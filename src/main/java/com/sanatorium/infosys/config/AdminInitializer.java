package com.sanatorium.infosys.config;

import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.repository.EmployeeRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    @Bean
    ApplicationRunner initAdmin(PasswordEncoder encoder, EmployeeRepository repo) {
        return args -> {
            if (repo.findByEmail("admin@sanatorium.local").isEmpty()) {
                Employee admin = new Employee();
                admin.setFullName("Администратор ССК");
                admin.setSpecialty("Администрирование");
                admin.setEmail("admin@sanatorium.local");
                admin.setRole(Role.ADMINISTRATOR);
                admin.setPassword(encoder.encode("admin123"));
                repo.save(admin);
            }
        };
    }
}

