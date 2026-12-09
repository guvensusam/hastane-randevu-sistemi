package com.hospital.pattern.observer;

/**
 * TASARIM DESENİ #3 (ZORUNLU): OBSERVER
 * Randevu yaşam döngüsü olaylarını (oluşturma, güncelleme, iptal, tamamlanma, gelmedi)
 * dinleyen tüm gözlemcilerin ortak arayüzü.
 */
public interface AppointmentObserver {
    void onAppointmentEvent(AppointmentEvent event);
}
