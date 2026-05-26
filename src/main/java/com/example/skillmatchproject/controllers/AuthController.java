package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.AuthResponseDTO;
import com.example.skillmatchproject.dtos.CompanyRegisterDTO;
import com.example.skillmatchproject.dtos.LoginRequestDTO;
import com.example.skillmatchproject.dtos.UserRegisterDTO;
import com.example.skillmatchproject.services.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register/user")
    public ResponseEntity<AuthResponseDTO> registerUser(@Valid @RequestBody UserRegisterDTO request) {
        return new ResponseEntity<>(authService.registerUser(request), HttpStatus.CREATED);
    }

    @PostMapping("/register/company")
    public ResponseEntity<AuthResponseDTO> registerCompany(@Valid @RequestBody CompanyRegisterDTO request) {
        return new ResponseEntity<>(authService.registerCompany(request), HttpStatus.CREATED);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request));
    }
}
