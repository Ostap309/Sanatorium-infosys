package com.sanatorium.infosys.service;

import com.sanatorium.infosys.model.ProcedureStatus;
import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.repository.ProcedureRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private final PatientRepository patientRepository;
    private final EmployeeRepository employeeRepository;
    private final ProcedureRepository procedureRepository;

    public Map<String, Long> collect() {
        LocalDateTime dayStart = LocalDate.now().atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        LocalDateTime weekAgo = dayStart.minusDays(7);

        Map<String, Long> stats = new LinkedHashMap<>();
        stats.put("Пациентов в системе", patientRepository.count());
        stats.put("Сотрудников — всего", employeeRepository.count());
        stats.put("— врачей", employeeRepository.countByRole(Role.DOCTOR));
        stats.put("— регистраторов", employeeRepository.countByRole(Role.REGISTRAR));
        stats.put("— администраторов", employeeRepository.countByRole(Role.ADMINISTRATOR));
        stats.put("Активных учётных записей сотрудников", employeeRepository.countByActive(true));
        stats.put("Отключённых учётных записей", employeeRepository.countByActive(false));
        stats.put("Процедур — всего", procedureRepository.count());
        stats.put("— запланировано", procedureRepository.countByStatus(ProcedureStatus.SCHEDULED));
        stats.put("— в работе", procedureRepository.countByStatus(ProcedureStatus.IN_PROGRESS));
        stats.put("— завершено", procedureRepository.countByStatus(ProcedureStatus.COMPLETED));
        stats.put("— отменено", procedureRepository.countByStatus(ProcedureStatus.CANCELLED));
        stats.put("Процедур на сегодня", procedureRepository.countByStartAtBetween(dayStart, dayEnd));
        stats.put("Завершено за последние 7 дней",
                procedureRepository.countByStatusAndStartAtBetween(ProcedureStatus.COMPLETED, weekAgo, LocalDateTime.now()));
        return stats;
    }
}

