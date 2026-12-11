package com.sanatorium.infosys.repository;

import com.sanatorium.infosys.model.Procedure;
import com.sanatorium.infosys.model.ProcedureStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ProcedureRepository extends JpaRepository<Procedure, Long> {

    List<Procedure> findByPatientIdOrderByStartAtAsc(Long patientId);

    @Query("""
            select count(p) from Procedure p
            where p.doctor.id = :doctorId
              and p.status <> com.sanatorium.infosys.model.ProcedureStatus.CANCELLED
              and p.startAt < :endAt
              and p.endAt > :startAt
              and (:excludeId is null or p.id <> :excludeId)
            """)
    long countDoctorOverlap(@Param("doctorId") Long doctorId,
                            @Param("startAt") LocalDateTime startAt,
                            @Param("endAt") LocalDateTime endAt,
                            @Param("excludeId") Long excludeId);

    long countByStatus(ProcedureStatus status);

    long countByStartAtBetween(LocalDateTime start, LocalDateTime end);

    long countByStatusAndStartAtBetween(ProcedureStatus status, LocalDateTime start, LocalDateTime end);
}

