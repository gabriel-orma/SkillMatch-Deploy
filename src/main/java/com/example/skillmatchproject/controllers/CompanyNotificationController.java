package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.services.AttemptService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/company/assessments")
@RequiredArgsConstructor
public class CompanyNotificationController {

    private final AttemptService attemptService;

    @PostMapping("/{assessmentId}/notify-user")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<String> notifySingleUser(
            @PathVariable Long assessmentId,
            @RequestBody Map<String, String> requestBody,
            Principal principal) {

        String companyEmail = principal.getName();
        String targetUserEmail = requestBody.get("userEmail");
        String message = requestBody.get("message");

        attemptService.notifySingleCandidate(assessmentId, companyEmail, targetUserEmail, message);
        return ResponseEntity.ok("Correo enviado exitosamente al candidato " + targetUserEmail);
    }

    @PostMapping("/{assessmentId}/notify-top")
    @PreAuthorize("hasRole('COMPANY')")
    public ResponseEntity<String> notifyTopCandidates(
            @PathVariable Long assessmentId,
            @RequestBody Map<String, Object> requestBody,
            Principal principal) {

        String companyEmail = principal.getName();
        int limit = ((Number) requestBody.get("limit")).intValue();
        String message = (String) requestBody.get("message");

        attemptService.notifyTopCandidates(assessmentId, companyEmail, limit, message);
        return ResponseEntity.ok("Correos enviados exitosamente al top " + limit + " de candidatos.");
    }
}
