package com.urbansync.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum GrievanceStatus {
    SUBMITTED("Submitted"),
    ACCEPTED("Accepted"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    DECLINED("Declined");

    private final String label;

    GrievanceStatus(String label) {
        this.label = label;
    }

    @JsonValue
    public String getLabel() {
        return label;
    }

    public boolean isActiveWorkload() {
        return this == SUBMITTED || this == ACCEPTED || this == IN_PROGRESS;
    }

    @JsonCreator
    public static GrievanceStatus fromValue(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        for (GrievanceStatus status : values()) {
            if (status.label.equalsIgnoreCase(trimmed) || status.name().equalsIgnoreCase(trimmed)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown grievance status: " + raw);
    }
}
