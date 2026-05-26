package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.ApplicationRequestDTO;
import com.example.skillmatchproject.dtos.ApplicationResponseDTO;
import com.example.skillmatchproject.entities.Application;
import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.JobOffer;
import com.example.skillmatchproject.entities.User;
import com.example.skillmatchproject.exceptions.DuplicateApplicationException;
import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.NoVacanciesLeftException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.ApplicationRepository;
import com.example.skillmatchproject.repositories.JobOfferRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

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
@DisplayName("ApplicationService Tests")
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JobOfferRepository jobOfferRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private ApplicationService applicationService;

    private User testUser;
    private Company testCompany;
    private JobOffer testJobOffer;
    private Application testApplication;
    private ApplicationRequestDTO requestDTO;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .firstName("Maria")
                .lastName("Garcia")
                .email("maria.garcia@uni.edu")
                .password("encoded_password")
                .build();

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

        testApplication = Application.builder()
                .id(1L)
                .user(testUser)
                .jobOffer(testJobOffer)
                .applicationDate(LocalDate.now())
                .status("PENDING")
                .build();

        requestDTO = new ApplicationRequestDTO();
        requestDTO.setJobOfferId(1L);
    }

    @Test
    @DisplayName("Should create application successfully when user has not applied and vacancies exist")
    void shouldCreateApplicationSuccessfullyWhenUserHasNotAppliedAndVacanciesExist() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(applicationRepository.existsByUserAndJobOffer(testUser, testJobOffer)).thenReturn(false);
        when(applicationRepository.countByJobOfferId(1L)).thenReturn(1L);
        when(applicationRepository.save(any(Application.class))).thenReturn(testApplication);
        when(modelMapper.map(any(Application.class), eq(ApplicationResponseDTO.class))).thenReturn(new ApplicationResponseDTO());

        ApplicationResponseDTO response = applicationService.createApplication("maria.garcia@uni.edu", requestDTO);

        assertThat(response).isNotNull();
        verify(applicationRepository).save(any(Application.class));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when user not found during application creation")
    void shouldThrowResourceNotFoundExceptionWhenUserNotFoundDuringApplicationCreation() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.createApplication("maria.garcia@uni.edu", requestDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when job offer not found during application creation")
    void shouldThrowResourceNotFoundExceptionWhenJobOfferNotFoundDuringApplicationCreation() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.createApplication("maria.garcia@uni.edu", requestDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Job Offer not found");
    }

    @Test
    @DisplayName("Should throw DuplicateApplicationException when user already applied")
    void shouldThrowDuplicateApplicationExceptionWhenUserAlreadyApplied() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(applicationRepository.existsByUserAndJobOffer(testUser, testJobOffer)).thenReturn(true);

        assertThatThrownBy(() -> applicationService.createApplication("maria.garcia@uni.edu", requestDTO))
                .isInstanceOf(DuplicateApplicationException.class)
                .hasMessageContaining("Ya te has postulado");
    }

    @Test
    @DisplayName("Should throw NoVacanciesLeftException when vacancy limit reached")
    void shouldThrowNoVacanciesLeftExceptionWhenVacancyLimitReached() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(applicationRepository.existsByUserAndJobOffer(testUser, testJobOffer)).thenReturn(false);
        when(applicationRepository.countByJobOfferId(1L)).thenReturn(3L);

        assertThatThrownBy(() -> applicationService.createApplication("maria.garcia@uni.edu", requestDTO))
                .isInstanceOf(NoVacanciesLeftException.class)
                .hasMessageContaining("límite de vacantes");
    }

    @Test
    @DisplayName("Should get applications by job offer when company owns the offer")
    void shouldGetApplicationsByJobOfferWhenCompanyOwnsTheOffer() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(applicationRepository.findByJobOfferId(1L)).thenReturn(Collections.singletonList(testApplication));
        when(modelMapper.map(any(Application.class), eq(ApplicationResponseDTO.class))).thenReturn(new ApplicationResponseDTO());

        List<ApplicationResponseDTO> response = applicationService.getApplicationsByJobOffer("recruiter@acme.com", 1L);

        assertThat(response).hasSize(1);
    }

    @Test
    @DisplayName("Should throw ForbiddenOperationException when company does not own the job offer")
    void shouldThrowForbiddenOperationExceptionWhenCompanyDoesNotOwnTheJobOffer() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));

        assertThatThrownBy(() -> applicationService.getApplicationsByJobOffer("other@company.com", 1L))
                .isInstanceOf(ForbiddenOperationException.class)
                .hasMessageContaining("No tienes permiso");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when job offer not found during get applications")
    void shouldThrowResourceNotFoundExceptionWhenJobOfferNotFoundDuringGetApplications() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> applicationService.getApplicationsByJobOffer("recruiter@acme.com", 1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should allow application when vacancies are exactly at limit minus one")
    void shouldAllowApplicationWhenVacanciesAreExactlyAtLimitMinusOne() {
        when(userRepository.findByEmail("maria.garcia@uni.edu")).thenReturn(Optional.of(testUser));
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(applicationRepository.existsByUserAndJobOffer(testUser, testJobOffer)).thenReturn(false);
        when(applicationRepository.countByJobOfferId(1L)).thenReturn(2L);
        when(applicationRepository.save(any(Application.class))).thenReturn(testApplication);
        when(modelMapper.map(any(Application.class), eq(ApplicationResponseDTO.class))).thenReturn(new ApplicationResponseDTO());

        ApplicationResponseDTO response = applicationService.createApplication("maria.garcia@uni.edu", requestDTO);

        assertThat(response).isNotNull();
    }
}
