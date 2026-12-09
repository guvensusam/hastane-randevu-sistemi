package com.hospital.repository;

import com.hospital.domain.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffRepository extends JpaRepository<Staff, Long> {
    boolean existsByEmployeeNumberIgnoreCase(String employeeNumber);
}
