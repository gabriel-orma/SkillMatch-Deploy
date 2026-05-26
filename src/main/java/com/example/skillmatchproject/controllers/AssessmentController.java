package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.services.AssessmentService;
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
public class AssessmentController {

    private final AssessmentService assessmentService;

    @PostMapping
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<AssessmentDetailDTO> createAssessment(
            @Valid @RequestBody AssessmentCreateDTO createDTO,
            Authentication authentication) {
        String companyEmail = authentication.getName();
        return new ResponseEntity<>(
                assessmentService.createAssessment(companyEmail, createDTO),
                HttpStatus.CREATED);
    }

    @PostMapping("/{id}/questions")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<QuestionResponseDTO> addQuestion(
            @PathVariable Long id,
            @Valid @RequestBody QuestionCreateDTO questionDTO,
            Authentication authentication) {
        String companyEmail = authentication.getName();
        return new ResponseEntity<>(
                assessmentService.addQuestionToAssessment(companyEmail, id, questionDTO),
                HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<AssessmentDetailDTO> getAssessmentById(
            @PathVariable Long id,
            Authentication auth) {
        return ResponseEntity.ok(assessmentService.getAssessmentById(id, auth));
    }
}
