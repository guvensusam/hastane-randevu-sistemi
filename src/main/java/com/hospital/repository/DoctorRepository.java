package com.hospital.repository;

import com.hospital.domain.entity.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);
    List<Doctor> findByDepartmentIdAndActiveTrueOrderByFirstNameAsc(Long departmentId);
    List<Doctor> findByActiveTrueOrderByFirstNameAsc();

    @Query("""
            SELECT d FROM Doctor d
            WHERE d.active = true
              AND (:departmentId IS NULL OR d.department.id = :departmentId)
              AND (:q IS NULL OR :q = ''
                OR LOWER(d.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.department.name) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY d.department.name ASC, d.firstName ASC
            """)
    List<Doctor> searchActiveDoctors(@Param("q") String query, @Param("departmentId") Long departmentId);

    @Query("""
            SELECT d FROM Doctor d
            WHERE (:departmentId IS NULL OR d.department.id = :departmentId)
              AND (:q IS NULL OR :q = ''
                OR LOWER(d.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.lastName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.licenseNumber) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.department.name) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY d.department.name ASC, d.firstName ASC
            """)
    List<Doctor> searchAllDoctors(@Param("q") String query, @Param("departmentId") Long departmentId);
}
