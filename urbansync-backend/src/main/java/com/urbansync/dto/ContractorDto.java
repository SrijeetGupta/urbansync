package com.urbansync.dto;

import com.urbansync.entity.Contractor;

public record ContractorDto(
        String id,
        String name,
        String email,
        String contact
) {
    public static ContractorDto from(Contractor contractor) {
        return new ContractorDto(
                contractor.getId(),
                contractor.getName(),
                contractor.getEmail(),
                contractor.getContact()
        );
    }
}
