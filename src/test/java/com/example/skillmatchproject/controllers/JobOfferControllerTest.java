package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.CandidateResultDTO;
import com.example.skillmatchproject.dtos.JobOfferCreateDTO;
import com.example.skillmatchproject.dtos.JobOfferDetailDTO;
import com.example.skillmatchproject.dtos.JobOfferResponseDTO;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import com.example.skillmatchproject.security.SecurityConfig;
import com.example.skillmatchproject.services.AttemptService;
import com.example.skillmatchproject.services.JobOfferService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(JobOfferController.class)
@Import(SecurityConfig.class)
@DisplayName("JobOfferController Integration Tests")
class JobOfferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private JobOfferService jobOfferService;

    @MockBean
    private AttemptService attemptService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CompanyRepository companyRepository;

    @Test
    @DisplayName("Should return 200 with paginated job offers when listing")
    void shouldReturn200WithPaginatedJobOffersWhenListing() throws Exception {
        JobOfferResponseDTO dto = new JobOfferResponseDTO();
        dto.setId(1L);
        dto.setTitle("Java Developer");
        dto.setCompanyName("Acme");
        when(jobOfferService.getAllJobOffers(any()))
                .thenReturn(new PageImpl<>(List.of(dto), PageRequest.of(0, 10), 1));

        mockMvc.perform(get("/api/v1/job-offers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Java Developer"))
                .andExpect(jsonPath("$.content[0].companyName").value("Acme"));
    }

    @Test
    @DisplayName("Should return 200 with job offer detail when ID exists")
    void shouldReturn200WithJobOfferDetailWhenIdExists() throws Exception {
        JobOfferDetailDTO detail = new JobOfferDetailDTO();
        detail.setId(10L);
        detail.setTitle("Java Developer");
        detail.setCompanyName("Acme");
        when(jobOfferService.getJobOfferById(10L)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/job-offers/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java Developer"));
    }

    @Test
    @DisplayName("Should return 404 when job offer ID does not exist")
    void shouldReturn404WhenJobOfferIdDoesNotExist() throws Exception {
        when(jobOfferService.getJobOfferById(anyLong()))
                .thenThrow(new ResourceNotFoundException("Job Offer not found with ID: 99"));

        mockMvc.perform(get("/api/v1/job-offers/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should return 201 when COMPANY user creates a valid job offer")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn201WhenCompanyUserCreatesValidJobOffer() throws Exception {
        JobOfferCreateDTO createDTO = new JobOfferCreateDTO();
        createDTO.setTitle("Java Developer");
        createDTO.setDescription("Build APIs");
        createDTO.setSalary(2500.0);
        createDTO.setVacancies(2);
        createDTO.setAssessmentDate(LocalDateTime.now().plusMonths(1));

        JobOfferDetailDTO detail = new JobOfferDetailDTO();
        detail.setId(1L);
        detail.setTitle("Java Developer");
        when(jobOfferService.createJobOffer(anyString(), any())).thenReturn(detail);

        mockMvc.perform(post("/api/v1/job-offers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Developer"));
    }

    @Test
    @DisplayName("Should return 403 when USER role tries to create a job offer")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserRoleTriesToCreateJobOffer() throws Exception {
        JobOfferCreateDTO createDTO = new JobOfferCreateDTO();
        createDTO.setTitle("Java Developer");
        createDTO.setDescription("Build APIs");
        createDTO.setSalary(2500.0);
        createDTO.setVacancies(2);
        createDTO.setAssessmentDate(LocalDateTime.now().plusMonths(1));

        mockMvc.perform(post("/api/v1/job-offers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 400 when creating job offer with invalid fields")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn400WhenCreatingJobOfferWithInvalidFields() throws Exception {
        JobOfferCreateDTO createDTO = new JobOfferCreateDTO();
        // No title, no description, no vacancies - validation should fail

        mockMvc.perform(post("/api/v1/job-offers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 200 when COMPANY fetches attempts for its job offer")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn200WhenCompanyFetchesAttemptsForItsJobOffer() throws Exception {
        CandidateResultDTO candidate = new CandidateResultDTO();
        candidate.setStudentName("Jane Smith");
        candidate.setStudentEmail("jane@test.com");
        candidate.setTotalScore(17.5);
        when(attemptService.getAttemptsByJobOffer(anyLong(), anyString()))
                .thenReturn(List.of(candidate));

        mockMvc.perform(get("/api/v1/job-offers/10/attempts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentName").value("Jane Smith"))
                .andExpect(jsonPath("$[0].totalScore").value(17.5));
    }

    @Test
    @DisplayName("Should return 403 when USER role fetches attempts for a job offer")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserRoleFetchesAttemptsForJobOffer() throws Exception {
        mockMvc.perform(get("/api/v1/job-offers/10/attempts"))
                .andExpect(status().isForbidden());
    }
}
