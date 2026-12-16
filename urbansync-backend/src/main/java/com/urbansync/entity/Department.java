package com.urbansync.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "departments", indexes = {
        @Index(name = "idx_departments_email", columnList = "email", unique = true),
        @Index(name = "idx_departments_code", columnList = "code", unique = true)
})
public class Department {

    @Id
    @Column(length = 36, nullable = false)
    private String id;

    @Column(length = 60, nullable = false, unique = true)
    private String code;

    @Column(length = 160, nullable = false, unique = true)
    private String name;

    @Column(length = 160, nullable = false)
    private String category;

    @Column(length = 120, nullable = false)
    private String head;

    @Column(length = 190, nullable = false, unique = true)
    private String email;

    @Column(name = "is_primary_roads", nullable = false)
    private boolean primaryRoads;

    @Column(name = "ai_enabled", nullable = false)
    private boolean aiEnabled;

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

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getHead() {
        return head;
    }

    public void setHead(String head) {
        this.head = head;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isPrimaryRoads() {
        return primaryRoads;
    }

    public void setPrimaryRoads(boolean primaryRoads) {
        this.primaryRoads = primaryRoads;
    }

    public boolean isAiEnabled() {
        return aiEnabled;
    }

    public void setAiEnabled(boolean aiEnabled) {
        this.aiEnabled = aiEnabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
