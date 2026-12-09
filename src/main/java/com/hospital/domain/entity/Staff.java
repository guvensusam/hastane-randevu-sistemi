package com.hospital.domain.entity;

import com.hospital.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.util.List;

@Entity
@Table(name = "staff_members")
public class Staff extends User {

    @Column(name = "employee_number", nullable = false, unique = true, length = 30)
    private String employeeNumber;

    @Column(name = "staff_department", length = 100)
    private String staffDepartment;

    public Staff() {
        setRole(Role.STAFF);
    }

    @Override
    public String getRoleDisplayName() {
        return "Hastane Personeli";
    }

    @Override
    public List<String> getAllowedPermissions() {
        return List.of(
                "PATIENT_CRUD",
                "DOCTOR_CRUD",
                "DEPARTMENT_CRUD",
                "SCHEDULE_MANAGE_ALL",
                "APPOINTMENT_VIEW_ALL",
                "WORKLOAD_VIEW",
                "CONFIG_MANAGE",
                "AUDIT_LOG_VIEW"
        );
    }

    public String getEmployeeNumber() {
        return employeeNumber;
    }

    public void setEmployeeNumber(String employeeNumber) {
        this.employeeNumber = employeeNumber;
    }

    public String getStaffDepartment() {
        return staffDepartment;
    }

    public void setStaffDepartment(String staffDepartment) {
        this.staffDepartment = staffDepartment;
    }
}
