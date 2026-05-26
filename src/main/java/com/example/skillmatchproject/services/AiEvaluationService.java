package com.example.skillmatchproject.services;

import com.example.skillmatchproject.entities.AssessmentAttempt;
import com.example.skillmatchproject.events.AttemptSubmittedEvent;
import com.example.skillmatchproject.repositories.AssessmentAttemptRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.annotation.Propagation;

import java.util.List;
import java.util.Map;

/**
 * Listens for {@link AttemptSubmittedEvent} and runs the Gemini evaluation
 * asynchronously so the submitting student's HTTP request returns quickly.
 *
 * <p>On success: persists totalScore + globalFeedback and sets status = "COMPLETED".
 * On failure: sets status = "AI_EVALUATION_FAILED" so a future job can retry.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiEvaluationService {

    private final AssessmentAttemptRepository attemptRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.url}")
    private String geminiUrl;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void evaluateAttempt(AttemptSubmittedEvent event) {
        log.info("Iniciando evaluación con IA para el intento ID: {}", event.getAttemptId());

        AssessmentAttempt attempt;
        try {
            attempt = attemptRepository.findById(event.getAttemptId())
                    .orElseThrow(() -> new RuntimeException("Attempt no encontrado"));
        } catch (Exception e) {
            log.error("No se encontró el intento {}: {}", event.getAttemptId(), e.getMessage());
            return;
        }

        try {
            String prompt = buildPrompt(attempt);
            Map<String, Object> requestBody = buildGeminiRequest(prompt);
            String geminiResponseRaw = restTemplate.postForObject(geminiUrl, requestBody, String.class);
            processAndSaveResult(attempt, geminiResponseRaw);
        } catch (Exception e) {
            log.error("Error al evaluar con IA el intento {}: {}", event.getAttemptId(), e.getMessage());
            attempt.setStatus("AI_EVALUATION_FAILED");
            attemptRepository.save(attempt);
        }
    }

    private String buildPrompt(AssessmentAttempt attempt) {
        StringBuilder sb = new StringBuilder();
        sb.append("Eres un evaluador técnico Senior. Evalúa las siguientes respuestas de un ")
                .append("candidato a una oferta de trabajo.\n");
        sb.append("Devuelve ÚNICAMENTE un JSON válido con dos campos: 'score' (un número del 0 al 20) ")
                .append("y 'feedback' (un breve texto con retroalimentación).\n\n");
        sb.append("Examen: ").append(attempt.getAssessment().getTitle()).append("\n\n");

        attempt.getAnswers().forEach(answer -> {
            sb.append("Pregunta: ").append(answer.getQuestion().getStatement()).append("\n");
            sb.append("Respuesta del candidato: ").append(answer.getResponseText()).append("\n\n");
        });

        return sb.toString();
    }

    private Map<String, Object> buildGeminiRequest(String prompt) {
        Map<String, Object> part = Map.of("text", prompt);
        Map<String, Object> content = Map.of("parts", List.of(part));
        return Map.of("contents", List.of(content));
    }

    private void processAndSaveResult(AssessmentAttempt attempt, String rawResponse) throws Exception {
        JsonNode rootNode = objectMapper.readTree(rawResponse);
        String aiText = rootNode.path("candidates").get(0)
                .path("content").path("parts").get(0)
                .path("text").asText();

        // Gemini sometimes wraps the JSON in ```json fences
        aiText = aiText.replace("```json", "").replace("```", "").trim();

        JsonNode resultNode = objectMapper.readTree(aiText);
        Double score = resultNode.path("score").asDouble();
        String feedback = resultNode.path("feedback").asText();

        attempt.setTotalScore(score);
        attempt.setGlobalFeedback(feedback);
        attempt.setStatus("COMPLETED");
        attemptRepository.save(attempt);

        log.info("Evaluación completada para el intento {}. Nota: {}", attempt.getId(), score);
    }
}
