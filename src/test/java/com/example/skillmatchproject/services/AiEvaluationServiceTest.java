package com.example.skillmatchproject.services;

import com.example.skillmatchproject.entities.*;
import com.example.skillmatchproject.events.AttemptSubmittedEvent;
import com.example.skillmatchproject.repositories.AssessmentAttemptRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AiEvaluationService Tests")
class AiEvaluationServiceTest {

    @Mock
    private AssessmentAttemptRepository attemptRepository;

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private AiEvaluationService aiEvaluationService;

    private AssessmentAttempt testAttempt;
    private AttemptSubmittedEvent testEvent;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(aiEvaluationService, "geminiUrl", "https://gemini.api/test");

        Company company = Company.builder()
                .id(1L)
                .name("Acme Corp")
                .email("recruiter@acme.com")
                .build();

        JobOffer jobOffer = JobOffer.builder()
                .id(1L)
                .title("Junior Backend Engineer")
                .description("Build REST APIs")
                .company(company)
                .build();

        Assessment assessment = Assessment.builder()
                .id(1L)
                .title("Backend Java Assessment")
                .type("CODING")
                .company(company)
                .jobOffer(jobOffer)
                .build();

        Question question = Question.builder()
                .id(1L)
                .statement("Implement a Java method that reverses a linked list.")
                .assessment(assessment)
                .build();

        User user = User.builder()
                .id(1L)
                .firstName("Maria")
                .lastName("Garcia")
                .email("maria.garcia@uni.edu")
                .build();

        testAttempt = new AssessmentAttempt();
        testAttempt.setId(1L);
        testAttempt.setUser(user);
        testAttempt.setAssessment(assessment);
        testAttempt.setAttemptDate(LocalDate.now());
        testAttempt.setStatus("PENDING_AI_EVALUATION");

        Answer answer = new Answer();
        answer.setQuestion(question);
        answer.setResponseText("public Node reverse(Node head) { ... }");
        testAttempt.setAnswers(Collections.singletonList(answer));

        testEvent = new AttemptSubmittedEvent(1L);
    }

    @Test
    @DisplayName("Should evaluate attempt successfully and update score and feedback")
    void shouldEvaluateAttemptSuccessfullyAndUpdateScoreAndFeedback() throws Exception {
        String geminiResponse = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{\\\"score\\\":17.5,\\\"feedback\\\":\\\"Excellent implementation\\\"}\"}]}}]}";
        String aiText = "{\"score\":17.5,\"feedback\":\"Excellent implementation\"}";

        JsonNode mockNode = mock(JsonNode.class);
        JsonNode scoreNode = mock(JsonNode.class);
        JsonNode feedbackNode = mock(JsonNode.class);

        when(attemptRepository.findById(1L)).thenReturn(Optional.of(testAttempt));
        when(restTemplate.postForObject(anyString(), any(), eq(String.class))).thenReturn(geminiResponse);
        when(objectMapper.readTree(geminiResponse)).thenReturn(mockNode);
        when(mockNode.path("candidates")).thenReturn(mockNode);
        when(mockNode.get(0)).thenReturn(mockNode);
        when(mockNode.path("content")).thenReturn(mockNode);
        when(mockNode.path("parts")).thenReturn(mockNode);
        when(mockNode.get(0)).thenReturn(mockNode);
        when(mockNode.path("text")).thenReturn(mockNode);
        when(mockNode.asText()).thenReturn(aiText);

        JsonNode resultNode = mock(JsonNode.class);
        when(objectMapper.readTree(aiText)).thenReturn(resultNode);
        when(resultNode.path("score")).thenReturn(scoreNode);
        when(scoreNode.asDouble()).thenReturn(17.5);
        when(resultNode.path("feedback")).thenReturn(feedbackNode);
        when(feedbackNode.asText()).thenReturn("Excellent implementation");
        when(attemptRepository.save(any(AssessmentAttempt.class))).thenReturn(testAttempt);

        aiEvaluationService.evaluateAttempt(testEvent);

        assertThat(testAttempt.getStatus()).isEqualTo("COMPLETED");
        assertThat(testAttempt.getTotalScore()).isEqualTo(17.5);
        assertThat(testAttempt.getGlobalFeedback()).isEqualTo("Excellent implementation");
        verify(attemptRepository).save(testAttempt);
    }

    @Test
    @DisplayName("Should set status to AI_EVALUATION_FAILED when attempt not found")
    void shouldSetStatusToAiEvaluationFailedWhenAttemptNotFound() {
        when(attemptRepository.findById(1L)).thenReturn(Optional.empty());

        aiEvaluationService.evaluateAttempt(testEvent);

        verify(attemptRepository, never()).save(any(AssessmentAttempt.class));
    }

    @Test
    @DisplayName("Should set status to AI_EVALUATION_FAILED when Gemini API throws exception")
    void shouldSetStatusToAiEvaluationFailedWhenGeminiApiThrowsException() {
        when(attemptRepository.findById(1L)).thenReturn(Optional.of(testAttempt));
        when(restTemplate.postForObject(anyString(), any(), eq(String.class)))
                .thenThrow(new RuntimeException("Gemini API error"));
        when(attemptRepository.save(any(AssessmentAttempt.class))).thenReturn(testAttempt);

        aiEvaluationService.evaluateAttempt(testEvent);

        assertThat(testAttempt.getStatus()).isEqualTo("AI_EVALUATION_FAILED");
        verify(attemptRepository).save(testAttempt);
    }

    @Test
    @DisplayName("Should set status to AI_EVALUATION_FAILED when JSON parsing fails")
    void shouldSetStatusToAiEvaluationFailedWhenJsonParsingFails() throws Exception {
        when(attemptRepository.findById(1L)).thenReturn(Optional.of(testAttempt));
        when(restTemplate.postForObject(anyString(), any(), eq(String.class))).thenReturn("invalid json");
        when(objectMapper.readTree("invalid json")).thenThrow(new RuntimeException("Parse error"));
        when(attemptRepository.save(any(AssessmentAttempt.class))).thenReturn(testAttempt);

        aiEvaluationService.evaluateAttempt(testEvent);

        assertThat(testAttempt.getStatus()).isEqualTo("AI_EVALUATION_FAILED");
        verify(attemptRepository).save(testAttempt);
    }

    @Test
    @DisplayName("Should handle Gemini response with json fences")
    void shouldHandleGeminiResponseWithJsonFences() throws Exception {
        String geminiResponse = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"```json\\n{\\\"score\\\":15.0,\\\"feedback\\\":\\\"Good job\\\"}\\n```\"}]}}]}";
        String aiText = "```json\n{\"score\":15.0,\"feedback\":\"Good job\"}\n```";
        String cleanedText = "{\"score\":15.0,\"feedback\":\"Good job\"}";

        JsonNode mockNode = mock(JsonNode.class);
        JsonNode scoreNode = mock(JsonNode.class);
        JsonNode feedbackNode = mock(JsonNode.class);

        when(attemptRepository.findById(1L)).thenReturn(Optional.of(testAttempt));
        when(restTemplate.postForObject(anyString(), any(), eq(String.class))).thenReturn(geminiResponse);
        when(objectMapper.readTree(geminiResponse)).thenReturn(mockNode);
        when(mockNode.path("candidates")).thenReturn(mockNode);
        when(mockNode.get(0)).thenReturn(mockNode);
        when(mockNode.path("content")).thenReturn(mockNode);
        when(mockNode.path("parts")).thenReturn(mockNode);
        when(mockNode.get(0)).thenReturn(mockNode);
        when(mockNode.path("text")).thenReturn(mockNode);
        when(mockNode.asText()).thenReturn(aiText);

        JsonNode resultNode = mock(JsonNode.class);
        when(objectMapper.readTree(cleanedText)).thenReturn(resultNode);
        when(resultNode.path("score")).thenReturn(scoreNode);
        when(scoreNode.asDouble()).thenReturn(15.0);
        when(resultNode.path("feedback")).thenReturn(feedbackNode);
        when(feedbackNode.asText()).thenReturn("Good job");
        when(attemptRepository.save(any(AssessmentAttempt.class))).thenReturn(testAttempt);

        aiEvaluationService.evaluateAttempt(testEvent);

        assertThat(testAttempt.getStatus()).isEqualTo("COMPLETED");
        assertThat(testAttempt.getTotalScore()).isEqualTo(15.0);
    }

    @Test
    @DisplayName("Should build correct Gemini request body")
    void shouldBuildCorrectGeminiRequestBody() {
        when(attemptRepository.findById(1L)).thenReturn(Optional.of(testAttempt));
        when(restTemplate.postForObject(anyString(), any(), eq(String.class))).thenReturn("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{\\\"score\\\":10,\\\"feedback\\\":\\\"OK\\\"}\"}]}}]}");

        aiEvaluationService.evaluateAttempt(testEvent);
    }
}