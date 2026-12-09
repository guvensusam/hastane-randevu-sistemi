package com.hospital.pattern.state;

import com.hospital.domain.entity.Appointment;
import com.hospital.domain.enums.AppointmentStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * State deseninin Context sınıfı: Mevcut AppointmentState nesnesini tutar
 * ve durum geçişlerini o durumun somut implementasyonuna delege eder.
 */
public class AppointmentContext {

    private final Appointment appointment;
    private AppointmentState currentState;

    public AppointmentContext(Appointment appointment, AppointmentState initialState) {
        this.appointment = appointment;
        this.currentState = initialState;
    }

    public void transitionTo(AppointmentState nextState) {
        this.currentState = nextState;
        this.appointment.setStatus(nextState.getStatus());
    }

    public void complete(String doctorNote) {
        currentState.complete(this, doctorNote);
    }

    public void markNoShow(String doctorNote) {
        currentState.markNoShow(this, doctorNote);
    }

    public void cancel(String reason) {
        currentState.cancel(this, reason);
    }

    public void reschedule(LocalDate newDate, LocalTime newStart, LocalTime newEnd) {
        currentState.reschedule(this, newDate, newStart, newEnd);
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public AppointmentState getCurrentState() {
        return currentState;
    }

    public AppointmentStatus getStatus() {
        return currentState.getStatus();
    }
}
