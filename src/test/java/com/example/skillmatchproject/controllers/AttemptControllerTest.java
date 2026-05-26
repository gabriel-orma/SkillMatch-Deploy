package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.dtos.AnswerRequestDTO;
import com.example.skillmatchproject.dtos.AttemptRequestDTO;
import com.example.skillmatchproject.dtos.AttemptResponseDTO;
import com.example.skillmatchproject.exceptions.AssessmentAlreadyCompletedException;
import com.example.skillmatchproject.exceptions.AssessmentNotStartedException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import com.example.skillmatchproject.security.SecurityConfig;
import com.example.skillmatchproject.services.AttemptService;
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

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AttemptController.class)
@Import(SecurityConfig.class)
@DisplayName("AttemptController Integration Tests")
class AttemptControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AttemptService attemptService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private CompanyRepository companyRepository;

    private AttemptRequestDTO buildValidAttempt() {
        AnswerRequestDTO answer = new AnswerRequestDTO();
        answer.setQuestionId(1L);
        answer.setResponseText("My answer");

        AttemptRequestDTO dto = new AttemptRequestDTO();
        dto.setAnswers(List.of(answer));
        return dto;
    }

    @Test
    @DisplayName("Should return 201 when USER submits a valid attempt")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn201WhenUserSubmitsValidAttempt() throws Exception {
        AttemptResponseDTO response = new AttemptResponseDTO();
        response.setId(1L);
        response.setAssessmentTitle("Java Assessment");
        response.setAttemptDate(LocalDate.now());
        response.setStatus("PENDING_AI_EVALUATION");
        when(attemptService.submitAttempt(anyString(), anyLong(), any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/assessments/20/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildValidAttempt())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_AI_EVALUATION"))
                .andExpect(jsonPath("$.assessmentTitle").value("Java Assessment"));
    }

    @Test
    @DisplayName("Should return 403 when COMPANY role tries to submit an attempt")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn403WhenCompanyRoleTriesToSubmitAttempt() throws Exception {
        mockMvc.perform(post("/api/v1/assessments/20/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildValidAttempt())))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should reject unauthenticated user trying to submit an attempt")
    void shouldRejectUnauthenticatedUserTryingToSubmitAttempt() throws Exception {
        mockMvc.perform(post("/api/v1/assessments/20/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildValidAttempt())))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    if (status != 401 && status != 403) {
                        throw new AssertionError("Expected 401 or 403 but got " + status);
                    }
                });
    }

    @Test
    @DisplayName("Should return 400 when submitting an attempt with empty answers list")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn400WhenSubmittingAttemptWithEmptyAnswersList() throws Exception {
        AttemptRequestDTO dto = new AttemptRequestDTO();
        dto.setAnswers(List.of()); // @NotEmpty should fail

        mockMvc.perform(post("/api/v1/assessments/20/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 400 when USER has not applied to the related job offer")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn400WhenUserHasNotAppliedToRelatedJobOffer() throws Exception {
        when(attemptService.submitAttempt(anyString(), anyLong(), any()))
                .thenThrow(new AssessmentNotStartedException(
                        "No puedes rendir este examen si no has postulado a la oferta de trabajo correspondiente."));

        mockMvc.perform(post("/api/v1/assessments/20/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildValidAttempt())))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Should return 400 when USER tries to submit an attempt twice")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn400WhenUserTriesToSubmitAttemptTwice() throws Exception {
        when(attemptService.submitAttempt(anyString(), anyLong(), any()))
                .thenThrow(new AssessmentAlreadyCompletedException(
                        "Ya has enviado tus respuestas para este examen anteriormente."));

        mockMvc.perform(post("/api/v1/assessments/20/attempts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(buildValidAttempt())))
                .andExpect(status().isBadRequest());
    }
}
