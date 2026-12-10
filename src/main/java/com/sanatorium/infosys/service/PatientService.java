package com.sanatorium.infosys.service;

import com.sanatorium.infosys.model.MedicalHistory;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.model.Sex;
import com.sanatorium.infosys.repository.PatientRepository;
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
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Пациент не найден"));
        switch (field) {
            case "fullName" -> {
                if (value.isBlank() || value.length() > 100)
                    throw new IllegalArgumentException("ФИО обязательно, до 100 символов");
                patient.setFullName(value.trim());
            }
            case "contactPhone" -> {
                if (value.length() > 20)
                    throw new IllegalArgumentException("Телефон до 20 символов");
                patient.setContactPhone(value);
            }
            case "insurancePolicy" -> {
                if (value.isBlank() || value.length() > 50)
                    throw new IllegalArgumentException("Полис обязателен, до 50 символов");
                patient.setInsurancePolicy(value.trim());
            }
            case "email" -> {
                if (!value.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
                    throw new IllegalArgumentException("Некорректный email");
                if (!value.equals(patient.getEmail()) && patientRepository.existsByEmail(value))
                    throw new IllegalArgumentException("Email уже занят");
                patient.setEmail(value);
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

    public void updateHistory(Long patientId, String bloodType, String rhFactor,
                              String chronicDiseases, String allergy) {
        MedicalHistory history = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Пациент не найден"))
                .getMedicalHistory();
        history.setBloodType(bloodType);
        history.setRhFactor(rhFactor);
        history.setChronicDiseases(chronicDiseases);
        history.setAllergy(allergy);
    }

}
