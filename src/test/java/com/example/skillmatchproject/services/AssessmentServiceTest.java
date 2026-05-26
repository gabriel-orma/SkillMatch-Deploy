package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.entities.*;
import com.example.skillmatchproject.exceptions.AssessmentNotStartedException;
import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AssessmentService Tests")
class AssessmentServiceTest {

    @Mock
    private AssessmentRepository assessmentRepository;

    @Mock
    private QuestionRepository questionRepository;

    @Mock
    private JobOfferRepository jobOfferRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private AssessmentService assessmentService;

    private Company testCompany;
    private JobOffer testJobOffer;
    private Assessment testAssessment;
    private Question testQuestion;
    private User testUser;
    private AssessmentCreateDTO createDTO;
    private QuestionCreateDTO questionCreateDTO;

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

        testQuestion = Question.builder()
                .id(1L)
                .statement("Implement a Java method that reverses a linked list.")
                .assessment(testAssessment)
                .build();

        testUser = User.builder()
                .id(1L)
                .firstName("Maria")
                .lastName("Garcia")
                .email("maria.garcia@uni.edu")
                .password("encoded_password")
                .build();

        createDTO = new AssessmentCreateDTO();
        createDTO.setTitle("Backend Java Assessment");
        createDTO.setType("CODING");
        createDTO.setVisibility("PRIVATE");
        createDTO.setJobOfferId(1L);

        questionCreateDTO = new QuestionCreateDTO();
        questionCreateDTO.setStatement("What is JPA?");
    }

    @Test
    @DisplayName("Should create assessment successfully when company owns the job offer")
    void shouldCreateAssessmentSuccessfullyWhenCompanyOwnsTheJobOffer() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(companyRepository.findByEmail("recruiter@acme.com")).thenReturn(Optional.of(testCompany));
        when(modelMapper.map(any(AssessmentCreateDTO.class), eq(Assessment.class))).thenReturn(testAssessment);
        when(assessmentRepository.save(any(Assessment.class))).thenReturn(testAssessment);
        when(modelMapper.map(any(Assessment.class), eq(AssessmentDetailDTO.class))).thenReturn(new AssessmentDetailDTO());

        AssessmentDetailDTO result = assessmentService.createAssessment("recruiter@acme.com", createDTO);

        assertThat(result).isNotNull();
        verify(assessmentRepository).save(any(Assessment.class));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when job offer not found during assessment creation")
    void shouldThrowResourceNotFoundExceptionWhenJobOfferNotFoundDuringAssessmentCreation() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> assessmentService.createAssessment("recruiter@acme.com", createDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Job Offer not found");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when company not found during assessment creation")
    void shouldThrowResourceNotFoundExceptionWhenCompanyNotFoundDuringAssessmentCreation() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(companyRepository.findByEmail("recruiter@acme.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> assessmentService.createAssessment("recruiter@acme.com", createDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Company not found");
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when company does not own the job offer")
    void shouldThrowForbiddenOperationExceptionWhenCompanyDoesNotOwnTheJobOffer() {
        Company otherCompany = Company.builder()
                .id(2L)
                .name("Other Corp")
                .email("other@company.com")
                .password("encoded_password")
                .build();

        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(companyRepository.findByEmail("other@company.com")).thenReturn(Optional.of(otherCompany));

        assertThatThrownBy(() -> assessmentService.createAssessment("other@company.com", createDTO))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("No tienes permiso");
    }

    @Test
    @DisplayName("Should add question to assessment when company owns it")
    void shouldAddQuestionToAssessmentWhenCompanyOwnsIt() {
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(questionRepository.save(any(Question.class))).thenReturn(testQuestion);
        when(modelMapper.map(any(Question.class), eq(QuestionResponseDTO.class))).thenReturn(new QuestionResponseDTO());

        QuestionResponseDTO result = assessmentService.addQuestionToAssessment("recruiter@acme.com", 1L, questionCreateDTO);

        assertThat(result).isNotNull();
        verify(questionRepository).save(any(Question.class));
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when adding question to non-owned assessment")
    void shouldThrowForbiddenOperationExceptionWhenAddingQuestionToNonOwnedAssessment() {
        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));

        assertThatThrownBy(() -> assessmentService.addQuestionToAssessment("other@company.com", 1L, questionCreateDTO))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("No tienes permiso");
    }

    @Test
    @DisplayName("Should get assessment by ID for company owner")
    void shouldGetAssessmentByIdForCompanyOwner() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("recruiter@acme.com");

        Collection<GrantedAuthority> companyAuthorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_COMPANY"));
        doReturn(companyAuthorities).when(auth).getAuthorities();

        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(questionRepository.findByAssessmentId(1L)).thenReturn(Collections.singletonList(testQuestion));
        when(modelMapper.map(any(Assessment.class), eq(AssessmentDetailDTO.class))).thenReturn(new AssessmentDetailDTO());
        when(modelMapper.map(any(Question.class), eq(QuestionResponseDTO.class))).thenReturn(new QuestionResponseDTO());

        AssessmentDetailDTO result = assessmentService.getAssessmentById(1L, auth);

        assertThat(result).isNotNull();
    }

    @Test
    @DisplayName("Should get assessment by ID for user who has applied")
    void shouldGetAssessmentByIdForUserWhoHasApplied() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("maria.garcia@uni.edu");

        Collection<GrantedAuthority> userAuthorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
        doReturn(userAuthorities).when(auth).getAuthorities();

        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(applicationRepository.existsByUserIdAndJobOfferId(1L, 1L)).thenReturn(true);
        when(questionRepository.findByAssessmentId(1L)).thenReturn(Collections.singletonList(testQuestion));
        when(modelMapper.map(any(Assessment.class), eq(AssessmentDetailDTO.class))).thenReturn(new AssessmentDetailDTO());
        when(modelMapper.map(any(Question.class), eq(QuestionResponseDTO.class))).thenReturn(new QuestionResponseDTO());

        AssessmentDetailDTO result = assessmentService.getAssessmentById(1L, auth);

        assertThat(result).isNotNull();
    }

    @Test
    @DisplayName("Should throw AssessmentNotStartedException when user has not applied")
    void shouldThrowAssessmentNotStartedExceptionWhenUserHasNotApplied() {
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("maria.garcia@uni.edu");

        Collection<GrantedAuthority> userAuthorities = Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"));
        doReturn(userAuthorities).when(auth).getAuthorities();

        when(assessmentRepository.findById(1L)).thenReturn(Optional.of(testAssessment));
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(applicationRepository.existsByUserIdAndJobOfferId(1L, 1L)).thenReturn(false);

        assertThatThrownBy(() -> assessmentService.getAssessmentById(1L, auth))
                .isInstanceOf(AssessmentNotStartedException.class)
                .hasMessageContaining("No puedes acceder");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when assessment not found")
    void shouldThrowResourceNotFoundExceptionWhenAssessmentNotFound() {
        Authentication auth = mock(Authentication.class);
        when(assessmentRepository.findById(99999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> assessmentService.getAssessmentById(99999L, auth))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Assessment not found");
    }
}