package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.AuthResponseDTO;
import com.example.skillmatchproject.dtos.CompanyRegisterDTO;
import com.example.skillmatchproject.dtos.LoginRequestDTO;
import com.example.skillmatchproject.dtos.UserRegisterDTO;
import com.example.skillmatchproject.exceptions.EmailAlreadyExistsException;
import com.example.skillmatchproject.exceptions.InvalidCredentialsException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import com.example.skillmatchproject.security.SecurityConfig;
import com.example.skillmatchproject.services.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@DisplayName("AuthController Integration Tests")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    // JwtAuthenticationFilter is a @Component picked up by the security config,
    // so its dependencies must be present (mocked) for the test context to start.
    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CompanyRepository companyRepository;

    @Test
    @DisplayName("Should return 201 with token when registering valid user")
    void shouldReturn201WithTokenWhenRegisteringValidUser() throws Exception {
        UserRegisterDTO dto = new UserRegisterDTO();
        dto.setEmail("user@test.com");
        dto.setPassword("password123");
        dto.setFirstName("John");
        dto.setLastName("Doe");

        AuthResponseDTO response = new AuthResponseDTO("jwt_token", 1L, "ROLE_USER");
        when(authService.registerUser(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt_token"))
                .andExpect(jsonPath("$.role").value("ROLE_USER"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("Should return 400 when registering user with invalid email")
    void shouldReturn400WhenRegisteringUserWithInvalidEmail() throws Exception {
        UserRegisterDTO dto = new UserRegisterDTO();
        dto.setEmail("not-an-email");
        dto.setPassword("password123");
        dto.setFirstName("John");
        dto.setLastName("Doe");

        mockMvc.perform(post("/api/v1/auth/register/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 400 when registering user with blank required fields")
    void shouldReturn400WhenRegisteringUserWithBlankRequiredFields() throws Exception {
        UserRegisterDTO dto = new UserRegisterDTO();
        // all required fields blank/null

        mockMvc.perform(post("/api/v1/auth/register/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 409 when registering user with duplicate email")
    void shouldReturn409WhenRegisteringUserWithDuplicateEmail() throws Exception {
        UserRegisterDTO dto = new UserRegisterDTO();
        dto.setEmail("dup@test.com");
        dto.setPassword("password123");
        dto.setFirstName("John");
        dto.setLastName("Doe");

        when(authService.registerUser(any()))
                .thenThrow(new EmailAlreadyExistsException("El email ya está registrado."));

        mockMvc.perform(post("/api/v1/auth/register/user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should return 201 with token when registering valid company")
    void shouldReturn201WithTokenWhenRegisteringValidCompany() throws Exception {
        CompanyRegisterDTO dto = new CompanyRegisterDTO();
        dto.setEmail("company@test.com");
        dto.setPassword("password123");
        dto.setName("TechCorp");

        AuthResponseDTO response = new AuthResponseDTO("jwt_company", 2L, "ROLE_COMPANY");
        when(authService.registerCompany(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register/company")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt_company"))
                .andExpect(jsonPath("$.role").value("ROLE_COMPANY"));
    }

    @Test
    @DisplayName("Should return 200 with token when login is successful")
    void shouldReturn200WithTokenWhenLoginIsSuccessful() throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail("user@test.com");
        dto.setPassword("password123");
        dto.setAccountType("USER");

        AuthResponseDTO response = new AuthResponseDTO("jwt_token", 1L, "ROLE_USER");
        when(authService.login(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt_token"));
    }

    @Test
    @DisplayName("Should return 401 when login credentials are invalid")
    void shouldReturn401WhenLoginCredentialsAreInvalid() throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        dto.setEmail("user@test.com");
        dto.setPassword("wrong");
        dto.setAccountType("USER");

        when(authService.login(any()))
                .thenThrow(new InvalidCredentialsException("Credenciales incorrectas."));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 400 when login is missing required fields")
    void shouldReturn400WhenLoginIsMissingRequiredFields() throws Exception {
        LoginRequestDTO dto = new LoginRequestDTO();
        // No email, password or accountType

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }
}
