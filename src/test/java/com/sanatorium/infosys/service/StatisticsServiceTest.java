package com.sanatorium.infosys.service;

import com.sanatorium.infosys.model.ProcedureStatus;
import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.repository.ProcedureRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock private PatientRepository patientRepository;
    @Mock private EmployeeRepository employeeRepository;
    @Mock private ProcedureRepository procedureRepository;

    @InjectMocks private StatisticsService service;

    @Test
    void collect_aggregatesAllCounters() {
        when(patientRepository.count()).thenReturn(10L);
        when(employeeRepository.count()).thenReturn(5L);
        when(employeeRepository.countByRole(Role.DOCTOR)).thenReturn(3L);
        when(employeeRepository.countByRole(Role.REGISTRAR)).thenReturn(1L);
        when(employeeRepository.countByRole(Role.ADMINISTRATOR)).thenReturn(1L);
        when(employeeRepository.countByActive(true)).thenReturn(4L);
        when(employeeRepository.countByActive(false)).thenReturn(1L);
        when(procedureRepository.count()).thenReturn(20L);
        when(procedureRepository.countByStatus(ProcedureStatus.SCHEDULED)).thenReturn(8L);
        when(procedureRepository.countByStatus(ProcedureStatus.IN_PROGRESS)).thenReturn(5L);
        when(procedureRepository.countByStatus(ProcedureStatus.COMPLETED)).thenReturn(6L);
        when(procedureRepository.countByStatus(ProcedureStatus.CANCELLED)).thenReturn(1L);
        when(procedureRepository.countByStartAtBetween(any(), any())).thenReturn(4L);
        when(procedureRepository.countByStatusAndStartAtBetween(any(), any(), any())).thenReturn(3L);

        Map<String, Long> stats = service.collect();

        assertEquals(14, stats.size());
        assertEquals(10L, stats.get("Пациентов в системе"));
        assertEquals(3L, stats.get("— врачей"));
        assertEquals(8L, stats.get("— запланировано"));
        assertEquals(4L, stats.get("Процедур на сегодня"));
        assertEquals(3L, stats.get("Завершено за последние 7 дней"));

        // окно «на сегодня»: start < end, сутки назад для 7-дневного среза
        verify(procedureRepository).countByStartAtBetween(any(), any());
        verify(procedureRepository).countByStatusAndStartAtBetween(
                org.mockito.ArgumentMatchers.eq(ProcedureStatus.COMPLETED), any(), any());
    }
}
