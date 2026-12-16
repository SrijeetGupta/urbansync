package com.urbansync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGrievanceRequest(
        String departmentId,
        String departmentName,
        @Size(max = 120, message = "Category must not exceed 120 characters.")
        String category,
        @NotBlank(message = "Road location / address is required.")
        @Size(max = 300, message = "Location must not exceed 300 characters.")
        String location,
        @Size(max = 200, message = "Landmark must not exceed 200 characters.")
        String landmark,
        @Size(max = 80, message = "Coordinates must not exceed 80 characters.")
        String coordinates,
        @NotBlank(message = "Detailed description is required.")
        String description,
        String beforeImageId
) {}
