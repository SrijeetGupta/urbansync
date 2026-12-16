package com.urbansync.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.urbansync.entity.Department;

public record DepartmentDto(
        String id,
        String name,
        String category,
        String head,
        String email,
        @JsonProperty("isPrimaryRoads")
        boolean primaryRoads,
        boolean aiEnabled,
        long activeComplaints
) {
    public static DepartmentDto from(Department dept, long activeComplaints) {
        return new DepartmentDto(
                dept.getId(),
                dept.getName(),
                dept.getCategory(),
                dept.getHead(),
                dept.getEmail(),
                dept.isPrimaryRoads(),
                dept.isAiEnabled(),
                activeComplaints
        );
    }
}
