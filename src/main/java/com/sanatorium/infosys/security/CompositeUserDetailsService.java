package com.sanatorium.infosys.security;

import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CompositeUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;
    private final PatientRepository patientRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return employeeRepository.findByEmail(email)
                .map(this::fromEmployee)
                .or(() -> patientRepository.findByEmail(email).map(this::fromPatient))
                .orElseThrow(() -> new UsernameNotFoundException("Пользователь не найден: " + email));
    }

    private UserDetails fromEmployee(Employee e) {
        return User.withUsername(e.getEmail())
                .password(e.getPassword())
                .roles(e.getRole().name())
                .disabled(!e.isActive())
                .build();
    }

    private UserDetails fromPatient(Patient p) {
        return User.withUsername(p.getEmail())
                .password(p.getPassword())
                .roles("PATIENT")
                .build();
    }
}
