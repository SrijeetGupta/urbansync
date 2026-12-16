package com.urbansync.dto;

import jakarta.validation.constraints.NotBlank;

public record AcceptGrievanceRequest(
        @NotBlank(message = "Contractor ID is required.")
        String contractorId,

        @NotBlank(message = "Department mobilization remark is required.")
        String remark
) {}
