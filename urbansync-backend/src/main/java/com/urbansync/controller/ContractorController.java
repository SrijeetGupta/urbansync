package com.urbansync.controller;

import com.urbansync.dto.ContractorDto;
import com.urbansync.dto.CreateContractorRequest;
import com.urbansync.service.ContractorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contractors")
public class ContractorController {

    private final ContractorService contractorService;

    public ContractorController(ContractorService contractorService) {
        this.contractorService = contractorService;
    }

    @GetMapping
    public ResponseEntity<List<ContractorDto>> listContractors() {
        return ResponseEntity.ok(contractorService.listAll());
    }

    @PostMapping
    public ResponseEntity<ContractorDto> createContractor(@Valid @RequestBody CreateContractorRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contractorService.createContractor(request));
    }
}
