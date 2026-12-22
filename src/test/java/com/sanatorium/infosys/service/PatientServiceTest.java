package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.exception.NotFoundException;
import com.sanatorium.infosys.model.MedicalHistory;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.model.Sex;
import com.sanatorium.infosys.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock private PatientRepository patientRepository;

    @InjectMocks private PatientService service;

    /** Реальная сущность, а не мок: сервису нужны её поля, а не только id. */
    private Patient patient() {
        Patient p = new Patient();
        p.setId(1L);
        p.setFullName("Иванов Иван");
        p.setEmail("ivanov@mail.ru");
        p.setInsurancePolicy("POL-100000");
        p.setSex(Sex.M);
        return p;
    }

    // ---------- updateField: общие ветки ----------

    @Test
    void updateField_unknownField_throws() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.updateField(1L, "password", "hack"));
        assertEquals("Недопустимое поле", e.getMessage());
        verifyNoInteractions(patientRepository);
    }

    @Test
    void updateField_patientNotFound_throws() {
        when(patientRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.updateField(1L, "fullName", "Петров Пётр"));
    }

    // ---------- updateField: fullName ----------

    @Test
    void updateField_fullName_appliesRuleAndSaves() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "fullName", "  Петров Пётр  ");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals("Петров Пётр", captor.getValue().getFullName()); // trim из правила
    }

    @Test
    void updateField_fullName_invalidRule_noSave() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateField(1L, "fullName", "петров пётр"));
        verify(patientRepository, never()).save(any());
    }

    // ---------- updateField: contactPhone / insurancePolicy ----------

    @Test
    void updateField_contactPhone_appliesRuleAndSaves() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "contactPhone", "+7 (900) 100-10-10");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals("+7 (900) 100-10-10", captor.getValue().getContactPhone());
    }

    @Test
    void updateField_insurancePolicy_appliesAndSaves() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "insurancePolicy", "POL-200000");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals("POL-200000", captor.getValue().getInsurancePolicy());
    }

    // ---------- updateField: email — три исхода ветки ----------

    @Test
    void updateField_email_sameValue_noDuplicateCheck() {
        Patient p = patient(); // email = ivanov@mail.ru
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "email", "ivanov@mail.ru");

        // на своё же значение проверка занятости не выполняется
        verify(patientRepository, never()).existsByEmail(any());
        verify(patientRepository).save(p);
    }

    @Test
    void updateField_email_taken_throws() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));
        when(patientRepository.existsByEmail("petrov@mail.ru")).thenReturn(true);

        DuplicateEmailException e = assertThrows(DuplicateEmailException.class,
                () -> service.updateField(1L, "email", "petrov@mail.ru"));
        assertEquals("Этот Email уже зарегистрирован", e.getMessage());
        verify(patientRepository, never()).save(any());
    }

    @Test
    void updateField_email_free_applies() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));
        when(patientRepository.existsByEmail("petrov@mail.ru")).thenReturn(false);

        service.updateField(1L, "email", "petrov@mail.ru");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals("petrov@mail.ru", captor.getValue().getEmail());
    }

    @Test
    void updateField_email_invalidFormat_noSave() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateField(1L, "email", "a@b"));
        verify(patientRepository, never()).save(any());
    }

    // ---------- updateField: dateOfBirth ----------

    @Test
    void updateField_dateOfBirth_parsesAndSaves() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "dateOfBirth", "1990-05-10");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals(LocalDate.of(1990, 5, 10), captor.getValue().getDateOfBirth());
    }

    @Test
    void updateField_dateOfBirth_invalid_noSave() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        assertThrows(java.time.format.DateTimeParseException.class,
                () -> service.updateField(1L, "dateOfBirth", "не-дата"));
        verify(patientRepository, never()).save(any());
    }

    // ---------- updateField: sex — обе ветки if ----------

    @Test
    void updateField_sex_blank_setsNull() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "sex", "   ");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertNull(captor.getValue().getSex());
    }

    @Test
    void updateField_sex_value_applies() {
        Patient p = patient(); // был M
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateField(1L, "sex", "F");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        assertEquals(Sex.F, captor.getValue().getSex());
    }

    @Test
    void updateField_sex_invalid_throws() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        // valueOf бросает IllegalArgumentException с техническим текстом —
        // фиксируем тип; формулировку можно улучшить в коде (см. замечания)
        assertThrows(IllegalArgumentException.class,
                () -> service.updateField(1L, "sex", "X"));
        verify(patientRepository, never()).save(any());
    }

    // ---------- updateHistory ----------

    @Test
    void updateHistory_patientNotFound_throws() {
        when(patientRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.updateHistory(1L, "A", "+", "—", "—"));
    }

    @Test
    void updateHistory_createsHistoryWhenAbsent() {
        Patient p = patient(); // medicalHistory == null
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateHistory(1L, "A", "+", "нет", "нет");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        Patient saved = captor.getValue();
        assertNotNull(saved.getMedicalHistory());               // история создана
        assertSame(saved, saved.getMedicalHistory().getPatient()); // обратная ссылка
        assertEquals("A", saved.getMedicalHistory().getBloodType());
        assertEquals("+", saved.getMedicalHistory().getRhFactor());
        assertEquals("нет", saved.getMedicalHistory().getChronicDiseases());
        assertEquals("нет", saved.getMedicalHistory().getAllergy());
    }

    @Test
    void updateHistory_updatesExisting() {
        Patient p = patient();
        MedicalHistory existing = new MedicalHistory();
        existing.setBloodType("0");
        existing.setRhFactor("-");
        p.setMedicalHistory(existing);
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.updateHistory(1L, "B", "+", "гипертония", "поллиноз");

        ArgumentCaptor<Patient> captor = ArgumentCaptor.forClass(Patient.class);
        verify(patientRepository).save(captor.capture());
        MedicalHistory h = captor.getValue().getMedicalHistory();
        assertSame(existing, h);                       // существующая, не новая
        assertEquals("B", h.getBloodType());
        assertEquals("+", h.getRhFactor());
        assertEquals("гипертония", h.getChronicDiseases());
        assertEquals("поллиноз", h.getAllergy());
    }

    // ---------- getPatient ----------

    @Test
    void getPatient_returnsPatient() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));
        assertSame(p, service.getPatient(1L));
    }

    @Test
    void getPatient_notFound_throws() {
        when(patientRepository.findById(1L)).thenReturn(Optional.empty());
        NotFoundException e = assertThrows(NotFoundException.class,
                () -> service.getPatient(1L));
        assertEquals("Пациент не найден", e.getMessage());
    }
}
