package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.ApplicationRequestDTO;
import com.example.skillmatchproject.dtos.ApplicationResponseDTO;
import com.example.skillmatchproject.services.ApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping("/applications")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApplicationResponseDTO> createApplication(
            @Valid @RequestBody ApplicationRequestDTO requestDTO,
            Authentication authentication) {
        String userEmail = authentication.getName();
        ApplicationResponseDTO response = applicationService.createApplication(userEmail, requestDTO);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/job-offers/{id}/applications")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<List<ApplicationResponseDTO>> getApplicationsByJobOffer(
            @PathVariable Long id,
            Authentication authentication) {
        String companyEmail = authentication.getName();
        return ResponseEntity.ok(applicationService.getApplicationsByJobOffer(companyEmail, id));
    }
}
