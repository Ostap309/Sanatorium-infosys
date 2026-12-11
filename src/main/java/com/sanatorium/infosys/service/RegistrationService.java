package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.model.MedicalHistory;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.web.dto.PatientRegistrationDto;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final PatientRepository patientRepository;
    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public void registerPatient(PatientRegistrationDto dto) {
        if (patientRepository.existsByEmail(dto.getEmail()) || employeeRepository.existsByEmail(dto.getEmail())) {
            throw new DuplicateEmailException("Этот email уже зарегистрирован");
        }
        Patient patient = new Patient();
        patient.setFullName(dto.getFullName());
        patient.setDateOfBirth(dto.getDateOfBirth());
        patient.setSex(dto.getSex());
        patient.setContactPhone(dto.getContactPhone());
        patient.setInsurancePolicy(dto.getInsurancePolicy());
        patient.setEmail(dto.getEmail());
        patient.setPassword(passwordEncoder.encode(dto.getPassword()));
        MedicalHistory history = new MedicalHistory();
        history.setPatient(patient);
        patient.setMedicalHistory(history);
        patientRepository.save(patient);
    }
}

