package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.User;
import com.example.skillmatchproject.exceptions.EmailAlreadyExistsException;
import com.example.skillmatchproject.exceptions.InvalidCredentialsException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ModelMapper modelMapper;

    @Transactional
    public AuthResponseDTO registerUser(UserRegisterDTO request) {
        if (userRepository.existsByEmail(request.getEmail())
                || companyRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("El email ya está registrado.");
        }

        User user = modelMapper.map(request, User.class);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        User savedUser = userRepository.save(user);

        String jwtToken = jwtService.generateToken(savedUser.getEmail(), savedUser.getId(), "ROLE_USER");
        return new AuthResponseDTO(jwtToken, savedUser.getId(), "ROLE_USER");
    }

    @Transactional
    public AuthResponseDTO registerCompany(CompanyRegisterDTO request) {
        if (userRepository.existsByEmail(request.getEmail())
                || companyRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException("El email ya está registrado.");
        }

        Company company = modelMapper.map(request, Company.class);
        company.setPassword(passwordEncoder.encode(request.getPassword()));
        Company savedCompany = companyRepository.save(company);

        String jwtToken = jwtService.generateToken(savedCompany.getEmail(), savedCompany.getId(), "ROLE_COMPANY");
        return new AuthResponseDTO(jwtToken, savedCompany.getId(), "ROLE_COMPANY");
    }

    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO request) {
        if ("USER".equalsIgnoreCase(request.getAccountType())) {
            User user = userRepository.findByEmail(request.getEmail())
                    .orElseThrow(() -> new InvalidCredentialsException("Credenciales incorrectas."));

            if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                throw new InvalidCredentialsException("Credenciales incorrectas.");
            }

            String jwtToken = jwtService.generateToken(user.getEmail(), user.getId(), "ROLE_USER");
            return new AuthResponseDTO(jwtToken, user.getId(), "ROLE_USER");

        } else if ("COMPANY".equalsIgnoreCase(request.getAccountType())) {
            Company company = companyRepository.findByEmail(request.getEmail())
                    .orElseThrow(() -> new InvalidCredentialsException("Credenciales incorrectas."));

            if (!passwordEncoder.matches(request.getPassword(), company.getPassword())) {
                throw new InvalidCredentialsException("Credenciales incorrectas.");
            }

            String jwtToken = jwtService.generateToken(company.getEmail(), company.getId(), "ROLE_COMPANY");
            return new AuthResponseDTO(jwtToken, company.getId(), "ROLE_COMPANY");

        } else {
            throw new IllegalArgumentException("accountType debe ser USER o COMPANY.");
        }
    }
}
