package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.exception.NotFoundException;
import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.validation.PatientRules;
import com.sanatorium.infosys.web.dto.EmployeeCreateDto;
import com.sanatorium.infosys.web.dto.EmployeeEditDto;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public List<Employee> findAll() {
        return employeeRepository.findAll();
    }

    public Employee getEmployee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Сотрудник не найден"));
    }

    @Transactional
    public void create(EmployeeCreateDto dto) {
        String email = PatientRules.email(dto.getEmail());
        if (employeeRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("Этот Email уже занят");
        }
        Employee e = new Employee();
        e.setFullName(PatientRules.fullName(dto.getFullName()));
        e.setEmail(email);
        e.setSpecialty(dto.getSpecialty());
        e.setRole(dto.getRole());
        e.setPassword(passwordEncoder.encode(dto.getPassword()));
        e.setActive(true);
        employeeRepository.save(e);
    }

    @Transactional
    public void update(Long id, EmployeeEditDto dto, String currentEmail) {
        Employee e = getEmployee(id);
        if (e.getEmail().equals(currentEmail) && dto.getRole() != Role.ADMINISTRATOR) {
            throw new IllegalArgumentException("Нельзя снять роль администратора с себя");
        }
        e.setFullName(PatientRules.fullName(dto.getFullName()));
        e.setSpecialty(dto.getSpecialty());
        e.setRole(dto.getRole());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            e.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        employeeRepository.save(e);
    }

    @Transactional
    public void toggleActive(Long id, String currentEmail) {
        Employee e = getEmployee(id);
        if (e.getEmail().equals(currentEmail)) {
            throw new IllegalArgumentException("Нельзя отключить собственную учётную запись");
        }
        e.setActive(!e.isActive());
        employeeRepository.save(e);
    }
}

