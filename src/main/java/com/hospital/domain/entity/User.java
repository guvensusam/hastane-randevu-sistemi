package com.hospital.domain.entity;

import com.hospital.domain.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

import java.util.List;

/**
 * ABSTRACT CLASS #2: User
 * Hasta (Patient), Doktor (Doctor) ve Personel (Staff) kullanıcılarının ortak
 * kimlik, iletişim ve rol bazlı yetkilendirme davranışlarını tanımlar.
 * Veritabanında JOINED kalıtım stratejisi ile normalize tablo yapısı oluşturur.
 */
@Entity
@Table(name = "users")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class User extends BaseEntity {

    @Column(name = "username", nullable = false, unique = true, length = 60)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 128)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @Column(name = "email", nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "phone", length = 30)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    public String getFullName() {
        return (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
    }

    public void updateContactInfo(String email, String phone) {
        if (email != null && !email.isBlank()) {
            this.email = email.trim();
        }
        if (phone != null) {
            this.phone = phone.trim();
        }
    }

    /**
     * Alt sınıfların kullanıcıya özgü rol başlığını döndürmesini sağlar.
     */
    public abstract String getRoleDisplayName();

    /**
     * Alt sınıfların rol bazlı yetki listesini polimorfik olarak sunmasını sağlar.
     */
    public abstract List<String> getAllowedPermissions();

    @Override
    public String getEntitySummary() {
        return getRoleDisplayName() + ": " + getFullName() + " (" + username + ")";
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
