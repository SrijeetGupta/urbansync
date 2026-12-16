package com.urbansync.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateContractorRequest(
        @NotBlank(message = "Contractor organization name is required.")
        @Size(max = 160, message = "Contractor name must not exceed 160 characters.")
        String name,

        @NotBlank(message = "Contractor email is required.")
        @Email(message = "Please enter a valid contractor email.")
        String email,

        @Size(max = 25, message = "Contact must not exceed 25 characters.")
        String contact
) {}
