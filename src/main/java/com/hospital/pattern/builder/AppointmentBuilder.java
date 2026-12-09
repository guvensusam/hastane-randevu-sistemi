package com.hospital.pattern.builder;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.entity.Doctor;
import com.hospital.domain.entity.Patient;
import com.hospital.domain.enums.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.util.UUID;

/**
 * EK TASARIM DESENİ #2: BUILDER
 * Çok parametreli Appointment nesnesinin adım adım, okunabilir ve geçerlilik
 * kuralları doğrulanarak (patient, doctor, tarih, saat aralığı) inşa edilmesini sağlar.
 */
public class AppointmentBuilder {

    private String appointmentCode;
    private Patient patient;
    private Doctor doctor;
    private LocalDate appointmentDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private AppointmentStatus status = AppointmentStatus.SCHEDULED;
    private String complaintNote;
    private String doctorNote;

    public static AppointmentBuilder builder() {
        return new AppointmentBuilder();
    }

    public AppointmentBuilder appointmentCode(String appointmentCode) {
        this.appointmentCode = appointmentCode;
        return this;
    }

    public AppointmentBuilder patient(Patient patient) {
        this.patient = patient;
        return this;
    }

    public AppointmentBuilder doctor(Doctor doctor) {
        this.doctor = doctor;
        return this;
    }

    public AppointmentBuilder appointmentDate(LocalDate appointmentDate) {
        this.appointmentDate = appointmentDate;
        return this;
    }

    public AppointmentBuilder timeRange(LocalTime startTime, LocalTime endTime) {
        this.startTime = startTime;
        this.endTime = endTime;
        return this;
    }

    public AppointmentBuilder status(AppointmentStatus status) {
        this.status = status;
        return this;
    }

    public AppointmentBuilder complaintNote(String complaintNote) {
        this.complaintNote = complaintNote;
        return this;
    }

    public AppointmentBuilder doctorNote(String doctorNote) {
        this.doctorNote = doctorNote;
        return this;
    }

    public Appointment build() {
        if (patient == null) {
            throw new IllegalStateException("Randevu oluşturmak için hasta zorunludur.");
        }
        if (doctor == null) {
            throw new IllegalStateException("Randevu oluşturmak için doktor zorunludur.");
        }
        if (appointmentDate == null) {
            throw new IllegalStateException("Randevu tarihi zorunludur.");
        }
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalStateException("Geçerli bir başlangıç ve bitiş saati belirtilmelidir.");
        }

        Appointment appointment = new Appointment();
        appointment.setAppointmentCode(
                (appointmentCode != null && !appointmentCode.isBlank())
                        ? appointmentCode
                        : "RND-" + Year.now().getValue() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase()
        );
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(appointmentDate);
        appointment.setStartTime(startTime);
        appointment.setEndTime(endTime);
        appointment.setStatus(status != null ? status : AppointmentStatus.SCHEDULED);
        appointment.setComplaintNote(complaintNote != null ? complaintNote.trim() : "");
        appointment.setDoctorNote(doctorNote != null ? doctorNote.trim() : "");
        return appointment;
    }
}
