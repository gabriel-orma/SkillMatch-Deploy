package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.CandidateResultDTO;
import com.example.skillmatchproject.dtos.JobOfferCreateDTO;
import com.example.skillmatchproject.dtos.JobOfferDetailDTO;
import com.example.skillmatchproject.dtos.JobOfferResponseDTO;
import com.example.skillmatchproject.services.AttemptService;
import com.example.skillmatchproject.services.JobOfferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/job-offers")
@RequiredArgsConstructor
public class JobOfferController {

    private final JobOfferService jobOfferService;
    private final AttemptService attemptService;

    @GetMapping
    public ResponseEntity<Page<JobOfferResponseDTO>> getAllJobOffers(
            @PageableDefault(size = 10, page = 0) Pageable pageable) {
        return ResponseEntity.ok(jobOfferService.getAllJobOffers(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobOfferDetailDTO> getJobOfferById(@PathVariable Long id) {
        return ResponseEntity.ok(jobOfferService.getJobOfferById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<JobOfferDetailDTO> createJobOffer(
            @Valid @RequestBody JobOfferCreateDTO createDTO,
            Authentication authentication) {
        String companyEmail = authentication.getName();
        JobOfferDetailDTO createdOffer = jobOfferService.createJobOffer(companyEmail, createDTO);
        return new ResponseEntity<>(createdOffer, HttpStatus.CREATED);
    }

    @GetMapping("/{id}/attempts")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<List<CandidateResultDTO>> getAttemptsByJobOffer(
            @PathVariable Long id,
            Authentication authentication) {
        String companyEmail = authentication.getName();
        return ResponseEntity.ok(attemptService.getAttemptsByJobOffer(id, companyEmail));
    }
}
