package com.urbansync.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Email ID is required.")
        @Email(message = "Please enter a valid Email ID.")
        String email,

        @NotBlank(message = "Password is required.")
        String password
) {}
