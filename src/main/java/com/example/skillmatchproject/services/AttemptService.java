package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.entities.*;
import com.example.skillmatchproject.events.AttemptSubmittedEvent;
import com.example.skillmatchproject.exceptions.AssessmentAlreadyCompletedException;
import com.example.skillmatchproject.exceptions.AssessmentNotStartedException;
import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttemptService {

    private final AssessmentAttemptRepository attemptRepository;
    private final AssessmentRepository assessmentRepository;
    private final UserRepository userRepository;
    private final QuestionRepository questionRepository;
    private final JobOfferRepository jobOfferRepository;
    private final ApplicationRepository applicationRepository;
    private final EmailService emailService;

    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public List<CandidateResultDTO> getAttemptsByJobOffer(Long jobOfferId, String companyEmail) {
        JobOffer jobOffer = jobOfferRepository.findById(jobOfferId)
                .orElseThrow(() -> new ResourceNotFoundException("Job Offer not found"));

        if (!jobOffer.getCompany().getEmail().equals(companyEmail)) {
            throw new ForbiddenOperationException(
                    "No tienes permiso para ver los resultados de esta oferta.");
        }

        List<AssessmentAttempt> attempts = attemptRepository.findByJobOfferIdOrderByTotalScoreDesc(jobOfferId);

        return attempts.stream().map(attempt -> {
            CandidateResultDTO dto = new CandidateResultDTO();
            dto.setAttemptId(attempt.getId());
            dto.setStudentName(attempt.getUser().getFirstName() + " " + attempt.getUser().getLastName());
            dto.setStudentEmail(attempt.getUser().getEmail());
            dto.setGithubUser(attempt.getUser().getGithubUser());
            dto.setTotalScore(attempt.getTotalScore());
            dto.setStatus(attempt.getStatus());
            dto.setGlobalFeedback(attempt.getGlobalFeedback());
            return dto;
        }).collect(Collectors.toList());
    }

    @Transactional
    public AttemptResponseDTO submitAttempt(String userEmail, Long assessmentId, AttemptRequestDTO requestDTO) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));

        Long jobOfferId = assessment.getJobOffer().getId();
        boolean hasApplied = applicationRepository.existsByUserIdAndJobOfferId(user.getId(), jobOfferId);
        if (!hasApplied) {
            throw new AssessmentNotStartedException(
                    "No puedes rendir este examen si no has postulado a la oferta de trabajo correspondiente.");
        }

        if (attemptRepository.existsByUserAndAssessment(user, assessment)) {
            throw new AssessmentAlreadyCompletedException(
                    "Ya has enviado tus respuestas para este examen anteriormente.");
        }

        AssessmentAttempt attempt = new AssessmentAttempt();
        attempt.setUser(user);
        attempt.setAssessment(assessment);
        attempt.setAttemptDate(LocalDate.now());
        attempt.setStatus("PENDING_AI_EVALUATION");

        List<Answer> answers = requestDTO.getAnswers().stream().map(dto -> {
            Question question = questionRepository.findById(dto.getQuestionId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Question not found with ID: " + dto.getQuestionId()));
            Answer answer = new Answer();
            answer.setAssessmentAttempt(attempt);
            answer.setQuestion(question);
            answer.setResponseText(dto.getResponseText());
            return answer;
        }).collect(Collectors.toList());

        attempt.setAnswers(answers);

        AssessmentAttempt savedAttempt = attemptRepository.save(attempt);


        String assessmentTitle = assessment.getTitle();

        eventPublisher.publishEvent(new AttemptSubmittedEvent(savedAttempt.getId()));

        AttemptResponseDTO response = new AttemptResponseDTO();
        response.setId(savedAttempt.getId());
        response.setAssessmentTitle(assessmentTitle);
        response.setAttemptDate(savedAttempt.getAttemptDate());
        response.setStatus(savedAttempt.getStatus());
        return response;
    }

    @Transactional(readOnly = true)
    public void notifySingleCandidate(Long assessmentId, String companyEmail,
                                      String targetUserEmail, String customMessage) {
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));

        if (!assessment.getJobOffer().getCompany().getEmail().equals(companyEmail)) {
            throw new ForbiddenOperationException(
                    "No tienes permiso para realizar esta acción.");
        }

        AssessmentAttempt attempt = attemptRepository
                .findByAssessmentIdAndUser_Email(assessmentId, targetUserEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "El candidato no ha rendido este examen."));

        sendNotificationEmail(attempt, customMessage);
    }

    @Transactional(readOnly = true)
    public void notifyTopCandidates(Long assessmentId, String companyEmail,
                                    int topLimit, String customMessage) {
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));

        if (!assessment.getJobOffer().getCompany().getEmail().equals(companyEmail)) {
            throw new ForbiddenOperationException(
                    "No tienes permiso para realizar esta acción.");
        }

        List<AssessmentAttempt> topAttempts = attemptRepository
                .findByAssessmentIdOrderByTotalScoreDesc(assessmentId)
                .stream()
                .limit(topLimit)
                .collect(Collectors.toList());

        for (AssessmentAttempt attempt : topAttempts) {
            sendNotificationEmail(attempt, customMessage);
        }
    }

    private void sendNotificationEmail(AssessmentAttempt attempt, String customMessage) {
        String jobOfferTitle = attempt.getAssessment().getJobOffer().getTitle();
        String assessmentTitle = attempt.getAssessment().getTitle();
        String candidateName = attempt.getUser().getFirstName();
        String candidateEmail = attempt.getUser().getEmail();
        Double score = attempt.getTotalScore();

        String subject = "Notificación de tu postulación: " + jobOfferTitle;

        StringBuilder html = new StringBuilder();
        html.append("<html><body>");
        html.append("<h2>Hola ").append(candidateName).append(",</h2>");
        html.append("<p>Nos comunicamos contigo respecto a tu postulación para la oferta de <b>")
                .append(jobOfferTitle).append("</b>.</p>");
        html.append("<p>Hemos revisado tus resultados en la prueba técnica <i>")
                .append(assessmentTitle).append("</i> ");
        if (score != null) {
            html.append("donde obtuviste un puntaje de <b>").append(score).append("</b>.</p>");
        } else {
            html.append(".</p>");
        }

        html.append("<div style='background-color: #f4f4f4; padding: 15px; ")
                .append("border-left: 5px solid #0056b3; margin: 20px 0;'>");
        html.append("<p><b>Mensaje de la empresa:</b></p>");
        html.append("<p>").append(
                customMessage == null ? "" : customMessage.replace("\n", "<br>")).append("</p>");
        html.append("</div>");

        html.append("<p>Gracias por tu interés en formar parte de nuestro equipo.</p>");
        html.append("</body></html>");

        emailService.sendHtmlEmail(candidateEmail, subject, html.toString());
    }
}
