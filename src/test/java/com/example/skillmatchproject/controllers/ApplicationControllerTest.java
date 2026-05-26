package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.ApplicationRequestDTO;
import com.example.skillmatchproject.dtos.ApplicationResponseDTO;
import com.example.skillmatchproject.exceptions.DuplicateApplicationException;
import com.example.skillmatchproject.exceptions.NoVacanciesLeftException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import com.example.skillmatchproject.security.SecurityConfig;
import com.example.skillmatchproject.services.ApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApplicationController.class)
@Import(SecurityConfig.class)
@DisplayName("ApplicationController Integration Tests")
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ApplicationService applicationService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CompanyRepository companyRepository;

    @Test
    @DisplayName("Should return 201 when USER creates a valid application")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn201WhenUserCreatesValidApplication() throws Exception {
        ApplicationRequestDTO requestDTO = new ApplicationRequestDTO();
        requestDTO.setJobOfferId(10L);

        ApplicationResponseDTO responseDTO = new ApplicationResponseDTO();
        responseDTO.setId(1L);
        responseDTO.setJobOfferTitle("Java Developer");
        responseDTO.setStudentEmail("user@test.com");
        when(applicationService.createApplication(anyString(), any())).thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobOfferTitle").value("Java Developer"));
    }

    @Test
    @DisplayName("Should return 403 when COMPANY role tries to create an application")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn403WhenCompanyRoleTriesToCreateApplication() throws Exception {
        ApplicationRequestDTO requestDTO = new ApplicationRequestDTO();
        requestDTO.setJobOfferId(10L);

        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should reject unauthenticated user trying to create an application")
    void shouldRejectUnauthenticatedUserTryingToCreateApplication() throws Exception {
        ApplicationRequestDTO requestDTO = new ApplicationRequestDTO();
        requestDTO.setJobOfferId(10L);

        // Spring Security's default entry point for stateless APIs may answer
        // 401 (Unauthorized) or 403 (Forbidden) depending on the configured
        // AuthenticationEntryPoint. Both are valid "denied access" responses.
        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status != 401 && status != 403) {
                        throw new AssertionError("Expected 401 or 403 but got " + status);
                    }
                });
    }

    @Test
    @DisplayName("Should return 400 when creating application with missing jobOfferId")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn400WhenCreatingApplicationWithMissingJobOfferId() throws Exception {
        ApplicationRequestDTO requestDTO = new ApplicationRequestDTO();
        // jobOfferId is null

        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 409 when USER applies twice to the same job offer")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn409WhenUserAppliesTwiceToSameJobOffer() throws Exception {
        ApplicationRequestDTO requestDTO = new ApplicationRequestDTO();
        requestDTO.setJobOfferId(10L);

        when(applicationService.createApplication(anyString(), any()))
                .thenThrow(new DuplicateApplicationException(
                        "Ya te has postulado a esta oferta laboral anteriormente."));

        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("Should return 400 when job offer has no vacancies left")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn400WhenJobOfferHasNoVacanciesLeft() throws Exception {
        ApplicationRequestDTO requestDTO = new ApplicationRequestDTO();
        requestDTO.setJobOfferId(10L);

        when(applicationService.createApplication(anyString(), any()))
                .thenThrow(new NoVacanciesLeftException(
                        "Lo sentimos, esta oferta ya ha alcanzado el límite de vacantes."));

        mockMvc.perform(post("/api/v1/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 200 when COMPANY lists applications for its job offer")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn200WhenCompanyListsApplicationsForItsJobOffer() throws Exception {
        ApplicationResponseDTO dto = new ApplicationResponseDTO();
        dto.setId(1L);
        dto.setStudentEmail("user@test.com");
        dto.setJobOfferTitle("Java Developer");
        when(applicationService.getApplicationsByJobOffer(anyString(), anyLong()))
                .thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/job-offers/10/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentEmail").value("user@test.com"));
    }

    @Test
    @DisplayName("Should return 403 when USER tries to list applications for a job offer")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserTriesToListApplicationsForJobOffer() throws Exception {
        mockMvc.perform(get("/api/v1/job-offers/10/applications"))
                .andExpect(status().isForbidden());
    }
}
