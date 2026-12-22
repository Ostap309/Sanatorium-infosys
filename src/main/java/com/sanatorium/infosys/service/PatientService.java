package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.exception.NotFoundException;
import com.sanatorium.infosys.model.MedicalHistory;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.model.Sex;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.validation.PatientRules;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class PatientService {

    private final PatientRepository patientRepository;

    private static final Set<String> EDITABLE = Set.of("fullName", "contactPhone", "insurancePolicy", "email", "dateOfBirth", "sex");

    public void updateField(Long patientId, String field, String value) {
        if (!EDITABLE.contains(field)) {
            throw new IllegalArgumentException("Недопустимое поле");
        }
        Patient patient = getPatient(patientId);
        switch (field) {
            case "fullName" -> patient.setFullName(PatientRules.fullName(value));
            case "contactPhone" -> patient.setContactPhone(PatientRules.phone(value));
            case "insurancePolicy" -> patient.setInsurancePolicy(PatientRules.policy(value));
            case "email" -> {
                String normalized = PatientRules.email(value);
                if (!normalized.equals(patient.getEmail()) && patientRepository.existsByEmail(normalized))
                    throw new DuplicateEmailException("Этот Email уже зарегистрирован");
                patient.setEmail(normalized);
            }
            case "dateOfBirth" -> {
                patient.setDateOfBirth(LocalDate.parse(value));
            }
            case "sex" -> {
                if (value.isBlank()) patient.setSex(null);
                else patient.setSex(Sex.valueOf(value));
            }
        }
        patientRepository.save(patient);
    }

    @Transactional
    public void updateHistory(Long patientId, String bloodType, String rhFactor,
                              String chronicDiseases, String allergy) {
        Patient patient = getPatient(patientId);
        MedicalHistory history = patient.getMedicalHistory();
        if (history == null) {
            history = new MedicalHistory();
            history.setPatient(patient);
            patient.setMedicalHistory(history);
        }
        history.setBloodType(bloodType);
        history.setRhFactor(rhFactor);
        history.setChronicDiseases(chronicDiseases);
        history.setAllergy(allergy);
        patientRepository.save(patient);
    }

    public Patient getPatient(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пациент не найден"));
    }

}
