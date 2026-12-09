package com.hospital.pattern.observer;

import com.hospital.domain.entity.Appointment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Somut Observer #1: Randevu olaylarında ilgili hastayı ve doktoru
 * AbstractNotificationChannel alt sınıfları üzerinden bilgilendirir.
 */
@Component
public class NotificationObserver implements AppointmentObserver {

    private final List<AbstractNotificationChannel> channels;

    public NotificationObserver(List<AbstractNotificationChannel> channels) {
        this.channels = channels;
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        Appointment appt = event.getAppointment();
        String title = event.getEventType().getLabel() + " (" + appt.getAppointmentCode() + ")";
        String patientBody = appt.getAppointmentDate() + " " + appt.getStartTime()
                + " tarihli " + appt.getDoctor().getTitledFullName()
                + " (" + appt.getDoctor().getDepartment().getName() + ") randevunuz: "
                + event.getDetails();
        String doctorBody = appt.getAppointmentDate() + " " + appt.getStartTime()
                + " tarihli hasta " + appt.getPatient().getFullName()
                + " randevusu için işlem: " + event.getDetails();

        for (AbstractNotificationChannel channel : channels) {
            channel.send(appt.getPatient(), title, patientBody);
            channel.send(appt.getDoctor(), title, doctorBody);
        }
    }
}
