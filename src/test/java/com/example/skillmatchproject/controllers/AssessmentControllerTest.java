package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.AssessmentCreateDTO;
import com.example.skillmatchproject.dtos.AssessmentDetailDTO;
import com.example.skillmatchproject.dtos.QuestionCreateDTO;
import com.example.skillmatchproject.dtos.QuestionResponseDTO;
import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import com.example.skillmatchproject.security.SecurityConfig;
import com.example.skillmatchproject.services.AssessmentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssessmentController.class)
@Import(SecurityConfig.class)
@DisplayName("AssessmentController Integration Tests")
class AssessmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AssessmentService assessmentService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CompanyRepository companyRepository;

    @Test
    @DisplayName("Should return 201 when COMPANY creates a valid assessment")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn201WhenCompanyCreatesValidAssessment() throws Exception {
        AssessmentCreateDTO createDTO = new AssessmentCreateDTO();
        createDTO.setTitle("Java Assessment");
        createDTO.setType("CODING");
        createDTO.setVisibility("PRIVATE");
        createDTO.setJobOfferId(1L);

        AssessmentDetailDTO detail = new AssessmentDetailDTO();
        detail.setId(1L);
        detail.setTitle("Java Assessment");
        when(assessmentService.createAssessment(anyString(), any())).thenReturn(detail);

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Java Assessment"));
    }

    @Test
    @DisplayName("Should return 403 when USER tries to create an assessment")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserTriesToCreateAssessment() throws Exception {
        AssessmentCreateDTO createDTO = new AssessmentCreateDTO();
        createDTO.setTitle("Java Assessment");
        createDTO.setType("CODING");
        createDTO.setVisibility("PRIVATE");
        createDTO.setJobOfferId(1L);

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 400 when creating an assessment with invalid fields")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn400WhenCreatingAssessmentWithInvalidFields() throws Exception {
        AssessmentCreateDTO createDTO = new AssessmentCreateDTO();
        // missing required fields

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 403 when COMPANY does not own the related job offer")
    @WithMockUser(username = "other@test.com", roles = "COMPANY")
    void shouldReturn403WhenCompanyDoesNotOwnRelatedJobOffer() throws Exception {
        AssessmentCreateDTO createDTO = new AssessmentCreateDTO();
        createDTO.setTitle("Java Assessment");
        createDTO.setType("CODING");
        createDTO.setVisibility("PRIVATE");
        createDTO.setJobOfferId(1L);

        when(assessmentService.createAssessment(anyString(), any()))
                .thenThrow(new ForbiddenOperationException(
                        "No tienes permiso para crear exámenes en esta oferta."));

        mockMvc.perform(post("/api/v1/assessments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 201 when COMPANY adds a valid question")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn201WhenCompanyAddsValidQuestion() throws Exception {
        QuestionCreateDTO questionDTO = new QuestionCreateDTO();
        questionDTO.setStatement("Implement a Java method that reverses a list.");

        QuestionResponseDTO responseDTO = new QuestionResponseDTO();
        responseDTO.setId(1L);
        responseDTO.setStatement("Implement a Java method that reverses a list.");
        when(assessmentService.addQuestionToAssessment(anyString(), anyLong(), any()))
                .thenReturn(responseDTO);

        mockMvc.perform(post("/api/v1/assessments/1/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(questionDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statement")
                        .value("Implement a Java method that reverses a list."));
    }

    @Test
    @DisplayName("Should return 403 when USER tries to add a question")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserTriesToAddQuestion() throws Exception {
        QuestionCreateDTO questionDTO = new QuestionCreateDTO();
        questionDTO.setStatement("What is JPA?");

        mockMvc.perform(post("/api/v1/assessments/1/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(questionDTO)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 200 when authenticated user fetches an assessment by ID")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn200WhenAuthenticatedUserFetchesAssessmentById() throws Exception {
        AssessmentDetailDTO detail = new AssessmentDetailDTO();
        detail.setId(1L);
        detail.setTitle("Java Assessment");
        when(assessmentService.getAssessmentById(eq(1L), any(Authentication.class)))
                .thenReturn(detail);

        mockMvc.perform(get("/api/v1/assessments/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java Assessment"));
    }

    @Test
    @DisplayName("Should reject unauthenticated user fetching an assessment")
    void shouldRejectUnauthenticatedUserFetchingAssessment() throws Exception {
        mockMvc.perform(get("/api/v1/assessments/1"))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status != 401 && status != 403) {
                        throw new AssertionError("Expected 401 or 403 but got " + status);
                    }
                });
    }

    @Test
    @DisplayName("Should return 404 when assessment ID does not exist")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn404WhenAssessmentIdDoesNotExist() throws Exception {
        when(assessmentService.getAssessmentById(eq(99L), any(Authentication.class)))
                .thenThrow(new ResourceNotFoundException("Assessment not found"));

        mockMvc.perform(get("/api/v1/assessments/99"))
                .andExpect(status().isNotFound());
    }
}
