package com.urbansync.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum Role {
    USER("user"),
    DEPARTMENT("department"),
    ADMIN("admin");

    private final String value;

    Role(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }

    public String authority() {
        return "ROLE_" + name();
    }

    @JsonCreator
    public static Role fromValue(String raw) {
        if (raw == null) {
            return null;
        }
        for (Role role : values()) {
            if (role.value.equalsIgnoreCase(raw.trim()) || role.name().equalsIgnoreCase(raw.trim())) {
                return role;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + raw);
    }
}
