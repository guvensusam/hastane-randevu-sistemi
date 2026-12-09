package com.hospital.domain.entity;

import com.hospital.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "patients")
public class Patient extends User {

    @Column(name = "patient_number", nullable = false, unique = true, length = 30)
    private String patientNumber;

    @Column(name = "tc_no", nullable = false, unique = true, length = 11)
    private String tcNo;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "blood_type", length = 10)
    private String bloodType;

    @Column(name = "address", length = 250)
    private String address;

    public Patient() {
        setRole(Role.PATIENT);
    }

    @Override
    public String getRoleDisplayName() {
        return "Hasta";
    }

    @Override
    public List<String> getAllowedPermissions() {
        return List.of(
                "PROFILE_VIEW_OWN",
                "PROFILE_UPDATE_OWN",
                "DOCTOR_SEARCH",
                "APPOINTMENT_CREATE_OWN",
                "APPOINTMENT_VIEW_OWN",
                "APPOINTMENT_RESCHEDULE_OWN",
                "APPOINTMENT_CANCEL_OWN",
                "NOTIFICATION_VIEW_OWN"
        );
    }

    public String getPatientNumber() {
        return patientNumber;
    }

    public void setPatientNumber(String patientNumber) {
        this.patientNumber = patientNumber;
    }

    public String getTcNo() {
        return tcNo;
    }

    public void setTcNo(String tcNo) {
        this.tcNo = tcNo;
    }

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public String getBloodType() {
        return bloodType;
    }

    public void setBloodType(String bloodType) {
        this.bloodType = bloodType;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }
}
