package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.NotFoundException;
import com.sanatorium.infosys.model.*;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.repository.ProcedureRepository;
import com.sanatorium.infosys.web.dto.ProcedureDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProcedureService {

    private final ProcedureRepository procedureRepository;
    private final PatientRepository patientRepository;
    private final EmployeeRepository employeeRepository;

    public List<Procedure> patientProcedures(Long patientId) {
        return procedureRepository.findByPatientIdOrderByStartAtAsc(patientId);
    }

    public List<Employee> doctors() {
        return employeeRepository.findByRole(Role.DOCTOR);
    }

    public void create(Long patientId, ProcedureDto dto) {
        save(null, patientId, dto);
    }

    public void update(Long procedureId, ProcedureDto dto) {
        Procedure existing = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new IllegalArgumentException("Процедура не найдена"));
        if (existing.getStatus() == ProcedureStatus.COMPLETED
                || existing.getStatus() == ProcedureStatus.CANCELLED) {
            throw new IllegalArgumentException("Завершённую или отменённую процедуру нельзя редактировать");
        }
        save(procedureId, existing.getPatient().getId(), dto);
    }

    private void save(Long id, Long patientId, ProcedureDto dto) {
        if (!dto.getStartAt().isBefore(dto.getEndAt())) {
            throw new IllegalArgumentException("Время начала должно быть раньше времени окончания");
        }
        if (dto.getStartAt().isBefore(LocalDateTime.now().minusMinutes(1))) {
            throw new IllegalArgumentException("Нельзя назначать процедуру в прошлом");
        }

        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new NotFoundException("Пациент не найден"));

        Employee doctor = null;
        if (dto.getDoctorId() != null) {
            doctor = employeeRepository.findById(dto.getDoctorId())
                    .orElseThrow(() -> new IllegalArgumentException("Врач не найден"));
            long overlaps = procedureRepository.countDoctorOverlap(
                    doctor.getId(), dto.getStartAt(), dto.getEndAt(), id);
            if (overlaps > 0) {
                throw new IllegalArgumentException("Врач в это время занят другой процедурой");
            }
        }

        Procedure procedure = (id == null)
                ? new Procedure()
                : procedureRepository.findById(id).orElseThrow();

        procedure.setTypeTitle(dto.getTypeTitle());
        procedure.setStartAt(dto.getStartAt());
        procedure.setEndAt(dto.getEndAt());
        procedure.setRoom(dto.getRoom());
        procedure.setDoctor(doctor);
        if (procedure.getStatus() == null) {
            procedure.setStatus(ProcedureStatus.SCHEDULED);
        }
        procedure.setPatient(patient);
        procedureRepository.save(procedure);
    }

    public void changeStatus(Long procedureId, ProcedureStatus next, boolean isDoctor) {
        Procedure procedure = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new NotFoundException("Процедура не найдена"));
        if (!isDoctor && next != ProcedureStatus.CANCELLED) {
            throw new IllegalArgumentException("Переводить в работу и завершать процедуры может только врач");
        }
        ProcedureStatus current = procedure.getStatus();
        boolean allowed =
                (current == ProcedureStatus.SCHEDULED && next == ProcedureStatus.IN_PROGRESS)
                        || (current == ProcedureStatus.IN_PROGRESS && next == ProcedureStatus.COMPLETED)
                        || (current == ProcedureStatus.SCHEDULED && next == ProcedureStatus.CANCELLED)
                        || (current == ProcedureStatus.IN_PROGRESS && next == ProcedureStatus.CANCELLED);
        if (!allowed) {
            throw new IllegalArgumentException("Недопустимый переход статуса");
        }
        procedure.setStatus(next);
        procedureRepository.save(procedure);
    }

    public void complete(Long procedureId, String result) {
        Procedure procedure = procedureRepository.findById(procedureId)
                .orElseThrow(() -> new NotFoundException("Процедура не найдена"));
        if (procedure.getStatus() != ProcedureStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Завершить можно только процедуру в прогрессе");
        }
        if (result == null || result.isBlank()) {
            throw new IllegalArgumentException("Заполните результат процедуры");
        }
        procedure.setStatus(ProcedureStatus.COMPLETED);
        procedure.setResult(result.trim());
        procedureRepository.save(procedure);
    }

    public void delete(Long procedureId) {
        procedureRepository.deleteById(procedureId);
    }

    public Long patientIdOf(Long procedureId) {
        return procedureRepository.findById(procedureId)
                .map(p -> p.getPatient().getId())
                .orElseThrow(() -> new NotFoundException("Процедура не найдена"));
    }
}

