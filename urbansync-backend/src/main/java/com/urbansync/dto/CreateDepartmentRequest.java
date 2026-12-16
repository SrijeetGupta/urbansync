package com.urbansync.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDepartmentRequest(
        @NotBlank(message = "Department name is required.")
        @Size(max = 160, message = "Department name must not exceed 160 characters.")
        String name,

        @Size(max = 160, message = "Category must not exceed 160 characters.")
        String category,

        @NotBlank(message = "Department head / official name is required.")
        @Size(max = 120, message = "Head name must not exceed 120 characters.")
        String head,

        @NotBlank(message = "Official email is required.")
        @Email(message = "Please enter a valid official email.")
        String email,

        String password
) {}
