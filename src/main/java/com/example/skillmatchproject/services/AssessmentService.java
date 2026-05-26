package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.*;
import com.example.skillmatchproject.entities.*;
import com.example.skillmatchproject.exceptions.AssessmentNotStartedException;
import com.example.skillmatchproject.exceptions.ForbiddenOperationException;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.*;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssessmentService {

    private final AssessmentRepository assessmentRepository;
    private final QuestionRepository questionRepository;
    private final JobOfferRepository jobOfferRepository;
    private final CompanyRepository companyRepository;
    private final ApplicationRepository applicationRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    @Transactional
    public AssessmentDetailDTO createAssessment(String companyEmail, AssessmentCreateDTO createDTO) {
        JobOffer jobOffer = jobOfferRepository.findById(createDTO.getJobOfferId())
                .orElseThrow(() -> new ResourceNotFoundException("Job Offer not found"));

        Company company = companyRepository.findByEmail(companyEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found"));

        if (!jobOffer.getCompany().getId().equals(company.getId())) {
            throw new ForbiddenOperationException(
                    "No tienes permiso para crear exámenes en esta oferta.");
        }

        Assessment assessment = modelMapper.map(createDTO, Assessment.class);
        assessment.setJobOffer(jobOffer);
        assessment.setCompany(company);

        Assessment savedAssessment = assessmentRepository.save(assessment);
        return modelMapper.map(savedAssessment, AssessmentDetailDTO.class);
    }

    @Transactional
    public QuestionResponseDTO addQuestionToAssessment(String companyEmail, Long assessmentId, QuestionCreateDTO questionDTO) {
        Assessment assessment = assessmentRepository.findById(assessmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));

        if (!assessment.getCompany().getEmail().equals(companyEmail)) {
            throw new ForbiddenOperationException(
                    "No tienes permiso para modificar este examen.");
        }

        Question question = new Question();
        question.setStatement(questionDTO.getStatement());
        question.setAssessment(assessment);

        Question savedQuestion = questionRepository.save(question);
        return modelMapper.map(savedQuestion, QuestionResponseDTO.class);
    }


    @Transactional(readOnly = true)
    public AssessmentDetailDTO getAssessmentById(Long id, Authentication auth) {
        Assessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found"));

        String principalEmail = auth.getName();
        boolean isCompany = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_COMPANY"::equals);

        if (isCompany) {
            if (!assessment.getCompany().getEmail().equals(principalEmail)) {
                throw new ForbiddenOperationException(
                        "No tienes permiso para ver este examen.");
            }
        } else {
            User user = userRepository.findByEmail(principalEmail)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));

            Long jobOfferId = assessment.getJobOffer().getId();
            boolean hasApplied = applicationRepository.existsByUserIdAndJobOfferId(user.getId(), jobOfferId);
            if (!hasApplied) {
                throw new AssessmentNotStartedException(
                        "No puedes acceder a esta evaluación porque no has postulado a la oferta de trabajo.");
            }
        }

        AssessmentDetailDTO dto = modelMapper.map(assessment, AssessmentDetailDTO.class);
        List<Question> questions = questionRepository.findByAssessmentId(id);
        dto.setQuestions(questions.stream()
                .map(q -> modelMapper.map(q, QuestionResponseDTO.class))
                .collect(Collectors.toList()));
        return dto;
    }
}
