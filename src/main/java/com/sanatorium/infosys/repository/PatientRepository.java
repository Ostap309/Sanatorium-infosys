package com.sanatorium.infosys.repository;

import com.sanatorium.infosys.model.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("""
            select p from Patient p
            where lower(p.fullName) like lower(concat('%', :q, '%'))
               or lower(p.email) like lower(concat('%', :q, '%'))
               or lower(p.insurancePolicy) like lower(concat('%', :q, '%'))
            """)
    Page<Patient> search(@Param("q") String q, Pageable pageable);

}
