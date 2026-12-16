package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "contractors", indexes = {
        @Index(name = "idx_contractors_email", columnList = "email", unique = true)
})
public class Contractor {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(length = 160, nullable = false)
    private String name;

    @Column(length = 190, nullable = false, unique = true)
    private String email;

    @Column(length = 25)
    private String contact;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
