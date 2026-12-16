package com.urbansync.dto;

import jakarta.validation.constraints.NotBlank;

public record RemarkRequest(
        @NotBlank(message = "Remark is required.")
        String remark
) {}
