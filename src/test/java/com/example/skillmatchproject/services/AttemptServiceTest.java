package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.entities.*;
import com.example.skillmatchproject.events.AttemptSubmittedEvent;
import com.example.skillmatchproject.exceptions.*;
import com.example.skillmatchproject.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AttemptService Tests")
class AttemptServiceTest {

    @Mock
    private AssessmentAttemptRepository attemptRepository;

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private JobOfferRepository jobOfferRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AttemptService attemptService;

    private User testUser;
    private Company testCompany;
    private JobOffer testJobOffer;
    private Assessment testAssessment;
    private Question testQuestion;
    private AssessmentAttempt testAttempt;
    private AttemptRequestDTO attemptRequestDTO;

    @BeforeEach
    void setUp() {
        testCompany = Company.builder()
                .id(1L)
                .name("Acme Corp")
                .email("recruiter@acme.com")
                .password("encoded_password")
                .build();

        testJobOffer = JobOffer.builder()
                .id(1L)
                .title("Junior Backend Engineer")
                .description("Build REST APIs")
                .salary(2500.00)
                .vacancies(3)
                .assessmentDate(LocalDateTime.now().plusMonths(2))
                .company(testCompany)
                .build();

        testAssessment = Assessment.builder()
                .id(1L)
                .title("Backend Java Assessment")
                .type("CODING")
                .visibility("PRIVATE")
                .company(testCompany)
                .jobOffer(testJobOffer)
                .build();

        testUser = User.builder()
                .id(1L)
                .firstName("Maria")
                .lastName("Garcia")
                .email("maria.garcia@uni.edu")
                .password("encoded_password")
                .githubUser("mariagarcia")
                .build();

        testQuestion = Question.builder()
                .id(1L)
                .statement("Implement a Java method that reverses a linked list.")
                .assessment(testAssessment)
                .build();

        testAttempt = new AssessmentAttempt();
        testAttempt.setId(1L);
        testAttempt.setUser(testUser);
        testAttempt.setAssessment(testAssessment);
        testAttempt.setAttemptDate(LocalDate.now());
        testAttempt.setStatus("PENDING_AI_EVALUATION");

        AnswerRequestDTO answerDTO = new AnswerRequestDTO();
        answerDTO.setQuestionId(1L);
        answerDTO.setResponseText("public Node reverse(Node head) { ... }");

        attemptRequestDTO = new AttemptRequestDTO();
        attemptRequestDTO.setAnswers(Collections.singletonList(answerDTO));
    }

    @Test
    @DisplayName("Should submit attempt successfully when user has applied and not submitted before")
    void shouldSubmitAttemptSuccessfullyWhenUserHasAppliedAndNotSubmittedBefore() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(applicationRepository.existsByUserIdAndJobOfferId(1L, 1L)).thenReturn(true);
        when(attemptRepository.existsByUserAndAssessment(testUser, testAssessment)).thenReturn(false);
        when(questionRepository.findById(1L)).thenReturn(Optional.of(testQuestion));
        when(attemptRepository.save(any(AssessmentAttempt.class))).thenReturn(testAttempt);

        AttemptResponseDTO result = attemptService.submitAttempt("maria.garcia@uni.edu", 1L, attemptRequestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getStatus()).isEqualTo("PENDING_AI_EVALUATION");
        verify(eventPublisher).publishEvent(any(AttemptSubmittedEvent.class));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when user not found during attempt submission")
    void shouldThrowResourceNotFoundExceptionWhenUserNotFoundDuringAttemptSubmission() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attemptService.submitAttempt("maria.garcia@uni.edu", 1L, attemptRequestDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when assessment not found during attempt submission")
    void shouldThrowResourceNotFoundExceptionWhenAssessmentNotFoundDuringAttemptSubmission() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(assessmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attemptService.submitAttempt("maria.garcia@uni.edu", 1L, attemptRequestDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Assessment not found");
    }

    @Test
    @DisplayName("Should throw AssessmentNotStartedException when user has not applied to job offer")
    void shouldThrowAssessmentNotStartedExceptionWhenUserHasNotAppliedToJobOffer() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(applicationRepository.existsByUserIdAndJobOfferId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> attemptService.submitAttempt("maria.garcia@uni.edu", 1L, attemptRequestDTO))
                .isInstanceOf(AssessmentNotStartedException.class)
                .hasMessageContaining("No puedes rendir este examen");
    }

    @Test
    @DisplayName("Should throw AssessmentAlreadyCompletedException when user already submitted attempt")
    void shouldThrowAssessmentAlreadyCompletedExceptionWhenUserAlreadySubmittedAttempt() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(applicationRepository.existsByUserIdAndJobOfferId(1L, 1L)).thenReturn(true);
        when(attemptRepository.existsByUserAndAssessment(testUser, testAssessment)).thenReturn(true);

        assertThatThrownBy(() -> attemptService.submitAttempt("maria.garcia@uni.edu", 1L, attemptRequestDTO))
                .isInstanceOf(AssessmentAlreadyCompletedException.class)
                .hasMessageContaining("Ya has enviado tus respuestas");
    }

    @Test
    @DisplayName("Should get attempts by job offer when company owns it")
    void shouldGetAttemptsByJobOfferWhenCompanyOwnsIt() {
        testAttempt.setTotalScore(15.5);
        testAttempt.setStatus("COMPLETED");
        testAttempt.setGlobalFeedback("Good job!");

        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(attemptRepository.findByJobOfferIdOrderByTotalScoreDesc(1L)).thenReturn(Collections.singletonList(testAttempt));

        List<CandidateResultDTO> result = attemptService.getAttemptsByJobOffer(1L, "recruiter@acme.com");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStudentEmail()).isEqualTo("maria.garcia@uni.edu");
        assertThat(result.get(0).getTotalScore()).isEqualTo(15.5);
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when company does not own job offer for attempts")
    void shouldThrowForbiddenOperationExceptionWhenCompanyDoesNotOwnJobOfferForAttempts() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));

        assertThatThrownBy(() -> attemptService.getAttemptsByJobOffer(1L, "other@company.com"))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("No tienes permiso");
    }

    @Test
    @DisplayName("Should notify single candidate successfully when company owns assessment")
    void shouldNotifySingleCandidateSuccessfullyWhenCompanyOwnsAssessment() {
        testAttempt.setTotalScore(18.0);
        testAttempt.setGlobalFeedback("Excellent!");

        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(attemptRepository.findByAssessmentIdAndUser_Email(1L, "maria.garcia@uni.edu")).thenReturn(Optional.of(testAttempt));

        attemptService.notifySingleCandidate(1L, "recruiter@acme.com", "maria.garcia@uni.edu", "Congratulations!");

        verify(emailService).sendHtmlEmail(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when candidate has not attempted assessment during notification")
    void shouldThrowResourceNotFoundExceptionWhenCandidateHasNotAttemptedAssessmentDuringNotification() {
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(attemptRepository.findByAssessmentIdAndUser_Email(1L, "maria.garcia@uni.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> attemptService.notifySingleCandidate(1L, "recruiter@acme.com", "maria.garcia@uni.edu", "Hello"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("no ha rendido este examen");
    }

    @Test
    @DisplayName("Should notify top candidates successfully")
    void shouldNotifyTopCandidatesSuccessfully() {
        testAttempt.setTotalScore(18.0);
        testAttempt.setStatus("COMPLETED");

        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(attemptRepository.findByAssessmentIdOrderByTotalScoreDesc(1L)).thenReturn(Collections.singletonList(testAttempt));

        attemptService.notifyTopCandidates(1L, "recruiter@acme.com", 3, "Top performer message");

        verify(emailService).sendHtmlEmail(anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when notifying from non-owning company")
    void shouldThrowForbiddenOperationExceptionWhenNotifyingFromNonOwningCompany() {
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));

        assertThatThrownBy(() -> attemptService.notifySingleCandidate(1L, "other@company.com", "maria@email.com", "Hello"))
                .isInstanceOf(ForbiddenOperationException.class);
    }
}
