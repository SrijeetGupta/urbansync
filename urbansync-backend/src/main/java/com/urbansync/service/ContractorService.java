package com.urbansync.service;

import com.urbansync.dto.ContractorDto;
import com.urbansync.dto.CreateContractorRequest;
import com.urbansync.entity.Contractor;
import com.urbansync.exception.ConflictException;
import com.urbansync.repository.ContractorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ContractorService {

    private final ContractorRepository contractorRepository;

    public ContractorService(ContractorRepository contractorRepository) {
        this.contractorRepository = contractorRepository;
    }

    public List<ContractorDto> listAll() {
        return contractorRepository.findAll().stream()
                .map(ContractorDto::from)
                .toList();
    }

    @Transactional
    public ContractorDto createContractor(CreateContractorRequest request) {
        String cleanEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (contractorRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new ConflictException("A contractor with this email already exists.");
        }

        Contractor contractor = new Contractor();
        contractor.setId("CON-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        contractor.setName(request.name().trim());
        contractor.setEmail(cleanEmail);
        contractor.setContact(request.contact() != null ? request.contact().trim() : null);
        contractor.setActive(true);

        return ContractorDto.from(contractorRepository.save(contractor));
    }
}
