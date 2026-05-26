package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.ApplicationRequestDTO;
import com.example.skillmatchproject.dtos.ApplicationResponseDTO;
import com.example.skillmatchproject.entities.Application;
import com.example.skillmatchproject.entities.JobOffer;
import com.example.skillmatchproject.entities.User;
import com.example.skillmatchproject.exceptions.DuplicateApplicationException;
import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.NoVacanciesLeftException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.ApplicationRepository;
import com.example.skillmatchproject.repositories.JobOfferRepository;
import com.example.skillmatchproject.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final JobOfferRepository jobOfferRepository;
    private final ModelMapper modelMapper;

    @Transactional
    public ApplicationResponseDTO createApplication(String userEmail, ApplicationRequestDTO requestDTO) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        JobOffer jobOffer = jobOfferRepository.findById(requestDTO.getJobOfferId())
                .orElseThrow(() -> new ResourceNotFoundException("Job Offer not found"));

        if (applicationRepository.existsByUserAndJobOffer(user, jobOffer)) {
            throw new DuplicateApplicationException(
                    "Ya te has postulado a esta oferta laboral anteriormente.");
        }

        long currentApplications = applicationRepository.countByJobOfferId(jobOffer.getId());
        if (currentApplications >= jobOffer.getVacancies()) {
            throw new NoVacanciesLeftException(
                    "Lo sentimos, esta oferta ya ha alcanzado el límite de vacantes.");
        }

        Application application = new Application();
        application.setUser(user);
        application.setJobOffer(jobOffer);
        application.setApplicationDate(LocalDate.now());
        application.setStatus("PENDING");

        Application savedApplication = applicationRepository.save(application);

        return toResponseDTO(savedApplication, user, jobOffer);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponseDTO> getApplicationsByJobOffer(String companyEmail, Long jobOfferId) {
        JobOffer jobOffer = jobOfferRepository.findById(jobOfferId)
                .orElseThrow(() -> new ResourceNotFoundException("Job Offer not found"));

        if (!jobOffer.getCompany().getEmail().equals(companyEmail)) {
            throw new ForbiddenOperationException(
                    "No tienes permiso para ver estas postulaciones.");
        }

        return applicationRepository.findByJobOfferId(jobOfferId).stream()
                .map(app -> toResponseDTO(app, app.getUser(), app.getJobOffer()))
                .collect(Collectors.toList());
    }

    private ApplicationResponseDTO toResponseDTO(Application app, User student, JobOffer jobOffer) {
        ApplicationResponseDTO dto = modelMapper.map(app, ApplicationResponseDTO.class);
        dto.setJobOfferTitle(jobOffer.getTitle());
        dto.setCompanyName(jobOffer.getCompany().getName());
        dto.setStudentFirstName(student.getFirstName());
        dto.setStudentLastName(student.getLastName());
        dto.setStudentEmail(student.getEmail());
        dto.setStudentGithubUser(student.getGithubUser());
        return dto;
    }
}
