package com.example.skillmatchproject.controllers;

import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import com.example.skillmatchproject.security.JwtService;
import com.example.skillmatchproject.security.SecurityConfig;
import com.example.skillmatchproject.services.AttemptService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CompanyNotificationController.class)
@Import(SecurityConfig.class)
@DisplayName("CompanyNotificationController Integration Tests")
class CompanyNotificationControllerTest {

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

    @Test
    @DisplayName("Should return 200 when COMPANY notifies a single candidate")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn200WhenCompanyNotifiesSingleCandidate() throws Exception {
        Map<String, String> body = Map.of(
                "userEmail", "candidate@test.com",
                "message", "Congratulations!"
        );
        doNothing().when(attemptService)
                .notifySingleCandidate(anyLong(), anyString(), anyString(), anyString());

        mockMvc.perform(post("/api/v1/company/assessments/20/notify-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("candidate@test.com")));
    }

    @Test
    @DisplayName("Should return 403 when USER tries to notify a single candidate")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserTriesToNotifySingleCandidate() throws Exception {
        Map<String, String> body = Map.of(
                "userEmail", "candidate@test.com",
                "message", "Hello"
        );

        mockMvc.perform(post("/api/v1/company/assessments/20/notify-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 403 when COMPANY does not own the related assessment")
    @WithMockUser(username = "other@test.com", roles = "COMPANY")
    void shouldReturn403WhenCompanyDoesNotOwnRelatedAssessment() throws Exception {
        Map<String, String> body = Map.of(
                "userEmail", "candidate@test.com",
                "message", "Hello"
        );
        doThrow(new ForbiddenOperationException("No tienes permiso para realizar esta acción."))
                .when(attemptService)
                .notifySingleCandidate(anyLong(), anyString(), anyString(), anyString());

        mockMvc.perform(post("/api/v1/company/assessments/20/notify-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Should return 404 when candidate has not attempted the assessment")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn404WhenCandidateHasNotAttemptedAssessment() throws Exception {
        Map<String, String> body = Map.of(
                "userEmail", "ghost@test.com",
                "message", "Hi"
        );
        doThrow(new ResourceNotFoundException("El candidato no ha rendido este examen."))
                .when(attemptService)
                .notifySingleCandidate(anyLong(), anyString(), anyString(), anyString());

        mockMvc.perform(post("/api/v1/company/assessments/20/notify-user")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Should return 200 when COMPANY notifies top candidates")
    @WithMockUser(username = "company@test.com", roles = "COMPANY")
    void shouldReturn200WhenCompanyNotifiesTopCandidates() throws Exception {
        Map<String, Object> body = Map.of("limit", 3, "message", "You made it!");
        doNothing().when(attemptService)
                .notifyTopCandidates(anyLong(), anyString(), anyInt(), anyString());

        mockMvc.perform(post("/api/v1/company/assessments/20/notify-top")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("3")));
    }

    @Test
    @DisplayName("Should return 403 when USER tries to notify top candidates")
    @WithMockUser(username = "user@test.com", roles = "USER")
    void shouldReturn403WhenUserTriesToNotifyTopCandidates() throws Exception {
        Map<String, Object> body = Map.of("limit", 3, "message", "Hi");

        mockMvc.perform(post("/api/v1/company/assessments/20/notify-top")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isForbidden());
    }
}
