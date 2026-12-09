package com.hospital.pattern.observer;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Observer deseninin Subject (Publisher) bileşeni.
 * Gözlemcileri dinamik olarak kaydeder (subscribe), çıkarır (unsubscribe) ve olay gerçekleştiğinde bildirir.
 */
@Component
public class AppointmentEventPublisher {

    private final List<AppointmentObserver> observers = new CopyOnWriteArrayList<>();

    public AppointmentEventPublisher(List<AppointmentObserver> initialObservers) {
        if (initialObservers != null) {
            observers.addAll(initialObservers);
        }
    }

    public void subscribe(AppointmentObserver observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unsubscribe(AppointmentObserver observer) {
        observers.remove(observer);
    }

    public void publish(AppointmentEvent event) {
        for (AppointmentObserver observer : observers) {
            observer.onAppointmentEvent(event);
        }
    }

    public int getObserverCount() {
        return observers.size();
    }
}
