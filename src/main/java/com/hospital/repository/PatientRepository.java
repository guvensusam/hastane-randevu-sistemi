package com.hospital.repository;

import com.hospital.domain.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByPatientNumberIgnoreCase(String patientNumber);
    boolean existsByTcNo(String tcNo);
    boolean existsByPatientNumberIgnoreCase(String patientNumber);

    @Query("""
            SELECT p FROM Patient p
            WHERE (:q IS NULL OR :q = ''
                OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(p.patientNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(p.tcNo) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY p.firstName ASC, p.lastName ASC
            """)
    List<Patient> searchPatients(@Param("q") String query);
}
