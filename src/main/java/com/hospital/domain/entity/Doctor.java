package com.hospital.domain.entity;

import com.hospital.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.List;

@Entity
@Table(name = "doctors")
public class Doctor extends User {

    @Column(name = "title", nullable = false, length = 50)
    private String title;

    @Column(name = "license_number", nullable = false, unique = true, length = 40)
    private String licenseNumber;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "polyclinic_room", length = 50)
    private String polyclinicRoom;

    @Column(name = "slot_duration_minutes", nullable = false)
    private int slotDurationMinutes = 30;

    public Doctor() {
        setRole(Role.DOCTOR);
    }

    public String getTitledFullName() {
        return (title != null && !title.isBlank() ? title + " " : "") + getFullName();
    }

    @Override
    public String getRoleDisplayName() {
        return "Doktor";
    }

    @Override
    public List<String> getAllowedPermissions() {
        return List.of(
                "APPOINTMENT_VIEW_ASSIGNED",
                "APPOINTMENT_UPDATE_STATUS_ASSIGNED",
                "APPOINTMENT_ADD_NOTE_ASSIGNED",
                "SCHEDULE_MANAGE_OWN",
                "DEPARTMENT_VIEW",
                "NOTIFICATION_VIEW_OWN"
        );
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public void setLicenseNumber(String licenseNumber) {
        this.licenseNumber = licenseNumber;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public String getPolyclinicRoom() {
        return polyclinicRoom;
    }

    public void setPolyclinicRoom(String polyclinicRoom) {
        this.polyclinicRoom = polyclinicRoom;
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public void setSlotDurationMinutes(int slotDurationMinutes) {
        this.slotDurationMinutes = slotDurationMinutes;
    }
}
