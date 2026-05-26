package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.AttemptRequestDTO;
import com.example.skillmatchproject.dtos.AttemptResponseDTO;
import com.example.skillmatchproject.services.AttemptService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/assessments")
@RequiredArgsConstructor
public class AttemptController {

    private final AttemptService attemptService;

    @PostMapping("/{id}/attempts")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<AttemptResponseDTO> submitAttempt(
            @PathVariable Long id,
            @Valid @RequestBody AttemptRequestDTO requestDTO,
            Authentication authentication) {
        String userEmail = authentication.getName();
        AttemptResponseDTO response = attemptService.submitAttempt(userEmail, id, requestDTO);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
