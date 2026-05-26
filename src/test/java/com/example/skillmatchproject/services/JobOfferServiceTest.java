package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.JobOfferCreateDTO;
import com.example.skillmatchproject.dtos.JobOfferDetailDTO;
import com.example.skillmatchproject.dtos.JobOfferResponseDTO;
import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.JobOffer;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.JobOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("JobOfferService Tests")
class JobOfferServiceTest {

    @Mock
    private JobOfferRepository jobOfferRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private JobOfferService jobOfferService;

    private Company testCompany;
    private JobOffer testJobOffer;
    private JobOfferCreateDTO createDTO;

    @BeforeEach
    void setUp() {
        testCompany = Company.builder()
                .id(1L)
                .name("Acme Corp")
                .email("recruiter@acme.com")
                .password("encoded_password")
                .description("A leading software company")
                .build();

        testJobOffer = JobOffer.builder()
                .id(1L)
                .title("Junior Backend Engineer")
                .description("Build REST APIs with Spring Boot")
                .salary(2500.00)
                .requirements("Java 17, Spring Boot, JPA")
                .vacancies(3)
                .assessmentDate(LocalDateTime.now().plusMonths(2))
                .company(testCompany)
                .build();

        createDTO = new JobOfferCreateDTO();
        createDTO.setTitle("Junior Backend Engineer");
        createDTO.setDescription("Build REST APIs with Spring Boot");
        createDTO.setSalary(2500.00);
        createDTO.setRequirements("Java 17, Spring Boot, JPA");
        createDTO.setVacancies(3);
        createDTO.setAssessmentDate(LocalDateTime.now().plusMonths(2));
    }

    @Test
    @DisplayName("Should return paginated job offers")
    void shouldReturnPaginatedJobOffers() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<JobOffer> jobOfferPage = new PageImpl<>(Collections.singletonList(testJobOffer));

        when(jobOfferRepository.findAll(pageable)).thenReturn(jobOfferPage);
        when(modelMapper.map(any(JobOffer.class), eq(JobOfferResponseDTO.class))).thenReturn(new JobOfferResponseDTO());

        Page<JobOfferResponseDTO> result = jobOfferService.getAllJobOffers(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(jobOfferRepository).findAll(pageable);
    }

    @Test
    @DisplayName("Should create job offer successfully when company exists")
    void shouldCreateJobOfferSuccessfullyWhenCompanyExists() {
        when(companyRepository.findByEmail("recruiter@acme.com")).thenReturn(Optional.of(testCompany));
        when(modelMapper.map(any(JobOfferCreateDTO.class), eq(JobOffer.class))).thenReturn(testJobOffer);
        when(jobOfferRepository.save(any(JobOffer.class))).thenReturn(testJobOffer);
        when(modelMapper.map(any(JobOffer.class), eq(JobOfferDetailDTO.class))).thenReturn(new JobOfferDetailDTO());

        JobOfferDetailDTO result = jobOfferService.createJobOffer("recruiter@acme.com", createDTO);

        assertThat(result).isNotNull();
        verify(jobOfferRepository).save(any(JobOffer.class));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when creating job offer for non-existent company")
    void shouldThrowResourceNotFoundExceptionWhenCreatingJobOfferForNonExistentCompany() {
        when(companyRepository.findByEmail("nonexistent@company.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobOfferService.createJobOffer("nonexistent@company.com", createDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Company not found");

        verify(jobOfferRepository, never()).save(any(JobOffer.class));
    }

    @Test
    @DisplayName("Should get job offer by ID when offer exists")
    void shouldGetJobOfferByIdWhenOfferExists() {
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(modelMapper.map(any(JobOffer.class), eq(JobOfferDetailDTO.class))).thenReturn(new JobOfferDetailDTO());

        JobOfferDetailDTO result = jobOfferService.getJobOfferById(1L);

        assertThat(result).isNotNull();
        verify(jobOfferRepository).findById(1L);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when getting non-existent job offer")
    void shouldThrowResourceNotFoundExceptionWhenGettingNonExistentJobOffer() {
        when(jobOfferRepository.findById(99999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> jobOfferService.getJobOfferById(99999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Job Offer not found");
    }

    @Test
    @DisplayName("Should set company name and description in detail DTO")
    void shouldSetCompanyNameAndDescriptionInDetailDto() {
        JobOfferDetailDTO detailDTO = new JobOfferDetailDTO();
        when(jobOfferRepository.findById(1L)).thenReturn(Optional.of(testJobOffer));
        when(modelMapper.map(any(JobOffer.class), eq(JobOfferDetailDTO.class))).thenReturn(detailDTO);

        JobOfferDetailDTO result = jobOfferService.getJobOfferById(1L);

        assertThat(result.getCompanyName()).isEqualTo("Acme Corp");
        assertThat(result.getCompanyDescription()).isEqualTo("A leading software company");
    }

    @Test
    @DisplayName("Should return empty page when no job offers exist")
    void shouldReturnEmptyPageWhenNoJobOffersExist() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<JobOffer> emptyPage = new PageImpl<>(Collections.emptyList());

        when(jobOfferRepository.findAll(pageable)).thenReturn(emptyPage);

        Page<JobOfferResponseDTO> result = jobOfferService.getAllJobOffers(pageable);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isEqualTo(0);
    }
}
