package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.NotFoundException;
import com.sanatorium.infosys.model.*;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.repository.ProcedureRepository;
import com.sanatorium.infosys.web.dto.ProcedureDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProcedureServiceTest {

    @Mock private ProcedureRepository procedureRepository;
    @Mock private PatientRepository patientRepository;
    @Mock private EmployeeRepository employeeRepository;

    @InjectMocks private ProcedureService service;

    // ---------- помощники ----------

    private Patient patient() {
        return mock(Patient.class);
    }

    private Patient patientWithId(long id) {
        Patient p = mock(Patient.class);
        doReturn(id).when(p).getId();
        return p;
    }

    private Employee doctor(long id) {
        Employee e = mock(Employee.class);
        doReturn(id).when(e).getId();
        return e;
    }

    private ProcedureDto dto(LocalDateTime start, LocalDateTime end, Long doctorId) {
        ProcedureDto dto = new ProcedureDto();
        dto.setTypeTitle(ProcedureType.MASSAGE);
        dto.setStartAt(start);
        dto.setEndAt(end);
        dto.setRoom("203");
        dto.setDoctorId(doctorId);
        return dto;
    }

    private Procedure procedure(ProcedureStatus status) {
        Procedure p = new Procedure();
        p.setTypeTitle(ProcedureType.MASSAGE);
        p.setStartAt(LocalDateTime.now().plusHours(1));
        p.setEndAt(LocalDateTime.now().plusHours(2));
        p.setStatus(status);
        return p;
    }

    // ---------- чтение ----------

    @Test
    void patientProcedures_delegatesToRepository() {
        when(procedureRepository.findByPatientIdOrderByStartAtAsc(1L))
                .thenReturn(List.of(procedure(ProcedureStatus.SCHEDULED)));
        assertEquals(1, service.patientProcedures(1L).size());
        verify(procedureRepository).findByPatientIdOrderByStartAtAsc(1L);
    }

    @Test
    void doctors_delegatesToRepository() {
        when(employeeRepository.findByRole(Role.DOCTOR))
                .thenReturn(List.of(mock(Employee.class)));
        assertEquals(1, service.doctors().size());
        verify(employeeRepository).findByRole(Role.DOCTOR);
    }

    // ---------- create / save ----------

    @Test
    void create_withoutDoctor_setsScheduledStatus() {
        Patient p = patient();
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));

        service.create(1L, dto(LocalDateTime.now().plusHours(1),
                LocalDateTime.now().plusHours(2), null));

        ArgumentCaptor<Procedure> captor = ArgumentCaptor.forClass(Procedure.class);
        verify(procedureRepository).save(captor.capture());
        Procedure saved = captor.getValue();
        assertEquals(ProcedureStatus.SCHEDULED, saved.getStatus());
        assertSame(p, saved.getPatient());
        assertNull(saved.getDoctor());
        assertEquals(ProcedureType.MASSAGE, saved.getTypeTitle());
        assertEquals("203", saved.getRoom());
    }

    @Test
    void create_withDoctor_checksOverlap() {
        Patient p = patient();
        Employee d = doctor(5L);
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p));
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(d));
        when(procedureRepository.countDoctorOverlap(eq(5L), any(), any(), isNull()))
                .thenReturn(0L);

        service.create(1L, dto(LocalDateTime.now().plusHours(1),
                LocalDateTime.now().plusHours(2), 5L));

        ArgumentCaptor<Procedure> captor = ArgumentCaptor.forClass(Procedure.class);
        verify(procedureRepository).save(captor.capture());
        assertSame(d, captor.getValue().getDoctor());
    }

    @Test
    void create_startNotBeforeEnd_throws() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, dto(
                        LocalDateTime.now().plusHours(2),
                        LocalDateTime.now().plusHours(1), null)));
        assertEquals("Время начала должно быть раньше времени окончания", e.getMessage());
        verifyNoInteractions(procedureRepository);
    }

    @Test
    void create_startEqualsEnd_throws() {
        // isBefore == false на равных — граница
        LocalDateTime t = LocalDateTime.now().plusHours(1);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, dto(t, t, null)));
        assertEquals("Время начала должно быть раньше времени окончания", e.getMessage());
    }

    @Test
    void create_pastStart_throws() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, dto(
                        LocalDateTime.now().minusMinutes(5),
                        LocalDateTime.now().plusHours(1), null)));
        assertEquals("Нельзя назначать процедуру в прошлом", e.getMessage());
    }

    @Test
    void create_patientNotFound_throwsNotFound() {
        when(patientRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.create(1L, dto(LocalDateTime.now().plusHours(1),
                        LocalDateTime.now().plusHours(2), null)));
    }

    @Test
    void create_doctorNotFound_throws() {
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient()));
        when(employeeRepository.findById(5L)).thenReturn(Optional.empty());
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, dto(LocalDateTime.now().plusHours(1),
                        LocalDateTime.now().plusHours(2), 5L)));
        assertEquals("Врач не найден", e.getMessage());
    }

    @Test
    void create_doctorBusy_throws() {
        Employee d = doctor(5L);
        when(patientRepository.findById(1L)).thenReturn(Optional.of(patient()));
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(d));
        when(procedureRepository.countDoctorOverlap(eq(5L), any(), any(), isNull()))
                .thenReturn(1L);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.create(1L, dto(LocalDateTime.now().plusHours(1),
                        LocalDateTime.now().plusHours(2), 5L)));
        assertEquals("Врач в это время занят другой процедурой", e.getMessage());
    }

    // ---------- update ----------

    @Test
    void update_notFound_throws() {
        when(procedureRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.update(9L, dto(LocalDateTime.now().plusHours(1),
                        LocalDateTime.now().plusHours(2), null)));
    }

    @Test
    void update_completed_throws() {
        when(procedureRepository.findById(9L))
                .thenReturn(Optional.of(procedure(ProcedureStatus.COMPLETED)));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.update(9L, dto(LocalDateTime.now().plusHours(1),
                        LocalDateTime.now().plusHours(2), null)));
        assertEquals("Завершённую или отменённую процедуру нельзя редактировать", e.getMessage());
    }

    @Test
    void update_cancelled_throws() {
        when(procedureRepository.findById(9L))
                .thenReturn(Optional.of(procedure(ProcedureStatus.CANCELLED)));
        assertThrows(IllegalArgumentException.class,
                () -> service.update(9L, dto(LocalDateTime.now().plusHours(1),
                        LocalDateTime.now().plusHours(2), null)));
    }

    @Test
    void update_inProgress_appliesFields() {
        Patient p = patientWithId(1L);
        Procedure existing = procedure(ProcedureStatus.IN_PROGRESS);
        existing.setPatient(p);
        when(procedureRepository.findById(9L)).thenReturn(Optional.of(existing));
        when(patientRepository.findById(1L)).thenReturn(Optional.of(p)); // save() перезагружает пациента

        LocalDateTime start = LocalDateTime.now().plusHours(3);
        LocalDateTime end = LocalDateTime.now().plusHours(4);
        service.update(9L, dto(start, end, null));

        ArgumentCaptor<Procedure> captor = ArgumentCaptor.forClass(Procedure.class);
        verify(procedureRepository).save(captor.capture());
        assertEquals(start, captor.getValue().getStartAt());
        assertEquals(end, captor.getValue().getEndAt());
        assertSame(p, captor.getValue().getPatient());
    }

    // ---------- changeStatus: матрица переходов ----------

    @Test
    void changeStatus_allowedTransitions() {
        record Case(ProcedureStatus from, ProcedureStatus to, boolean isDoctor) {}
        List<Case> cases = List.of(
                new Case(ProcedureStatus.SCHEDULED, ProcedureStatus.IN_PROGRESS, true),
                new Case(ProcedureStatus.IN_PROGRESS, ProcedureStatus.COMPLETED, true),
                new Case(ProcedureStatus.SCHEDULED, ProcedureStatus.CANCELLED, true),
                new Case(ProcedureStatus.SCHEDULED, ProcedureStatus.CANCELLED, false), // регистратор может отменить
                new Case(ProcedureStatus.IN_PROGRESS, ProcedureStatus.CANCELLED, true));

        for (Case c : cases) {
            Procedure p = procedure(c.from());
            when(procedureRepository.findById(9L)).thenReturn(Optional.of(p));
            service.changeStatus(9L, c.to(), c.isDoctor());
            assertEquals(c.to(), p.getStatus());
            verify(procedureRepository, times(1)).save(p);
            clearInvocations(procedureRepository);
        }
    }

    @Test
    void changeStatus_nonDoctor_cannotStartOrComplete() {
        Procedure p = procedure(ProcedureStatus.SCHEDULED);
        when(procedureRepository.findById(9L)).thenReturn(Optional.of(p));
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.changeStatus(9L, ProcedureStatus.IN_PROGRESS, false));
        assertEquals("Переводить в работу и завершать процедуры может только врач", e.getMessage());
        verify(procedureRepository, never()).save(any());
    }

    @Test
    void changeStatus_forbiddenTransitions_throws() {
        record Case(ProcedureStatus from, ProcedureStatus to) {}
        List<Case> cases = List.of(
                new Case(ProcedureStatus.SCHEDULED, ProcedureStatus.COMPLETED),  // без начала
                new Case(ProcedureStatus.IN_PROGRESS, ProcedureStatus.SCHEDULED), // назад
                new Case(ProcedureStatus.COMPLETED, ProcedureStatus.IN_PROGRESS), // из завершённой
                new Case(ProcedureStatus.COMPLETED, ProcedureStatus.CANCELLED),
                new Case(ProcedureStatus.CANCELLED, ProcedureStatus.IN_PROGRESS),
                new Case(ProcedureStatus.SCHEDULED, ProcedureStatus.SCHEDULED));  // в тот же статус

        for (Case c : cases) {
            Procedure p = procedure(c.from());
            when(procedureRepository.findById(9L)).thenReturn(Optional.of(p));
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> service.changeStatus(9L, c.to(), true), c.from() + " -> " + c.to());
            assertEquals("Недопустимый переход статуса", e.getMessage());
            clearInvocations(procedureRepository);
        }
    }

    @Test
    void changeStatus_notFound_throws() {
        when(procedureRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class,
                () -> service.changeStatus(9L, ProcedureStatus.CANCELLED, true));
    }

    // ---------- complete ----------

    @Test
    void complete_success_trimsResult() {
        Procedure p = procedure(ProcedureStatus.IN_PROGRESS);
        when(procedureRepository.findById(9L)).thenReturn(Optional.of(p));

        service.complete(9L, "  Пациент хорошо перенёс процедуру  ");

        ArgumentCaptor<Procedure> captor = ArgumentCaptor.forClass(Procedure.class);
        verify(procedureRepository).save(captor.capture());
        assertEquals(ProcedureStatus.COMPLETED, captor.getValue().getStatus());
        assertEquals("Пациент хорошо перенёс процедуру", captor.getValue().getResult());
    }

    @Test
    void complete_notInProgress_throws() {
        for (ProcedureStatus st : List.of(ProcedureStatus.SCHEDULED,
                ProcedureStatus.COMPLETED, ProcedureStatus.CANCELLED)) {
            when(procedureRepository.findById(9L))
                    .thenReturn(Optional.of(procedure(st)));
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> service.complete(9L, "результат"), st.name());
            assertEquals("Завершить можно только процедуру в прогрессе", e.getMessage());
            clearInvocations(procedureRepository);
        }
    }

    @Test
    void complete_nullOrBlankResult_throws() {
        for (String result : new String[]{null, "   "}) {
            when(procedureRepository.findById(9L))
                    .thenReturn(Optional.of(procedure(ProcedureStatus.IN_PROGRESS)));
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> service.complete(9L, result));
            assertEquals("Заполните результат процедуры", e.getMessage());
            verify(procedureRepository, never()).save(any());
            clearInvocations(procedureRepository);
        }
    }

    @Test
    void complete_notFound_throws() {
        when(procedureRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.complete(9L, "результат"));
    }

    // ---------- delete / patientIdOf ----------

    @Test
    void delete_delegatesToRepository() {
        service.delete(9L);
        verify(procedureRepository).deleteById(9L);
    }

    @Test
    void patientIdOf_returnsPatientId() {
        Procedure p = procedure(ProcedureStatus.SCHEDULED);
        p.setPatient(patientWithId(1L));
        when(procedureRepository.findById(9L)).thenReturn(Optional.of(p));
        assertEquals(1L, service.patientIdOf(9L));
    }

    @Test
    void patientIdOf_notFound_throws() {
        when(procedureRepository.findById(9L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.patientIdOf(9L));
    }
}
