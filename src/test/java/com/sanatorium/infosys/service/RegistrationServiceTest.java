package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.model.Sex;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.web.dto.PatientRegistrationDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock private PatientRepository patientRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private RegistrationService service;

    private PatientRegistrationDto dto() {
        PatientRegistrationDto dto = new PatientRegistrationDto();
        dto.setFullName("Иванов Иван");
        dto.setDateOfBirth(LocalDate.of(1995, 3, 15));
        dto.setSex(Sex.M);
        dto.setContactPhone("+7 (900) 100-10-10");
        dto.setInsurancePolicy("POL-100000");
        dto.setEmail("ivanov@mail.ru");
        dto.setPassword("password123");
        return dto;
    }

    @Test
    void registerPatient_emailTakenByPatient_throws() {
        when(patientRepository.existsByEmail("ivanov@mail.ru")).thenReturn(true);

        DuplicateEmailException e = assertThrows(DuplicateEmailException.class,
                () -> service.registerPatient(dto()));
        assertEquals("Этот email уже зарегистрирован", e.getMessage());

        // короткое замыкание ||: до employeeRepository дело не доходит
        verifyNoInteractions(employeeRepository);
        verify(patientRepository, never()).save(any());
    }

    @Test
    void registerPatient_emailTakenByEmployee_throws() {
        when(patientRepository.existsByEmail("ivanov@mail.ru")).thenReturn(false);
        when(employeeRepository.existsByEmail("ivanov@mail.ru")).thenReturn(true);

        DuplicateEmailException e = assertThrows(DuplicateEmailException.class,
                () -> service.registerPatient(dto()));
        assertEquals("Этот email уже зарегистрирован", e.getMessage());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void registerPatient_success_encodesPasswordAndCreatesHistory() {
        when(patientRepository.existsByEmail("ivanov@mail.ru")).thenReturn(false);
        when(employeeRepository.existsByEmail("ivanov@mail.ru")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");

        service.registerPatient(dto());

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        Patient saved = captor.getValue();

        assertEquals("Иванов Иван", saved.getFullName());
        assertEquals(LocalDate.of(1995, 3, 15), saved.getDateOfBirth());
        assertEquals(Sex.M, saved.getSex());
        assertEquals("+7 (900) 100-10-10", saved.getContactPhone());
        assertEquals("POL-100000", saved.getInsurancePolicy());
        assertEquals("ivanov@mail.ru", saved.getEmail());
        assertEquals("bcrypt-hash", saved.getPassword());       // не сырой пароль
        assertNotNull(saved.getMedicalHistory());                // история создана сразу
        assertSame(saved, saved.getMedicalHistory().getPatient()); // обратная ссылка
    }
}
