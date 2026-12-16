package com.urbansync.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Full name is required.")
        @Size(max = 120, message = "Name must not exceed 120 characters.")
        String name,

        @NotBlank(message = "Email ID is required.")
        @Email(message = "Please enter a valid Email ID.")
        String email,

        @NotBlank(message = "Contact number is required.")
        String contact,

        @NotBlank(message = "Address is required.")
        @Size(max = 300, message = "Address must not exceed 300 characters.")
        String address,

        @NotBlank(message = "Password is required.")
        @Size(min = 8, message = "Password must be at least 8 characters long.")
        String password
) {}
