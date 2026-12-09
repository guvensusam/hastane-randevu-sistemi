package com.hospital.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "departments")
public class Department extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "description", length = 300)
    private String description;

    @Column(name = "default_slot_minutes", nullable = false)
    private int defaultSlotMinutes = 30;

    @Override
    public String getEntitySummary() {
        return "Branş: " + name + " (" + defaultSlotMinutes + " dk)";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getDefaultSlotMinutes() {
        return defaultSlotMinutes;
    }

    public void setDefaultSlotMinutes(int defaultSlotMinutes) {
        this.defaultSlotMinutes = defaultSlotMinutes;
    }
}
