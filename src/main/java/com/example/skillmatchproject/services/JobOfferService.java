package com.example.skillmatchproject.services;

import com.example.skillmatchproject.dtos.JobOfferCreateDTO;
import com.example.skillmatchproject.dtos.JobOfferDetailDTO;
import com.example.skillmatchproject.dtos.JobOfferResponseDTO;
import com.example.skillmatchproject.entities.Company;
import com.example.skillmatchproject.entities.JobOffer;
import com.example.skillmatchproject.exceptions.ResourceNotFoundException;
import com.example.skillmatchproject.repositories.CompanyRepository;
import com.example.skillmatchproject.repositories.JobOfferRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class JobOfferService {

    private final JobOfferRepository jobOfferRepository;
    private final CompanyRepository companyRepository;
    private final ModelMapper modelMapper;

    @Transactional(readOnly = true)
    public Page<JobOfferResponseDTO> getAllJobOffers(Pageable pageable) {
        return jobOfferRepository.findAll(pageable).map(offer -> {
            JobOfferResponseDTO dto = modelMapper.map(offer, JobOfferResponseDTO.class);
            dto.setCompanyName(offer.getCompany().getName());
            return dto;
        });
    }

    @Transactional
    public JobOfferDetailDTO createJobOffer(String companyEmail, JobOfferCreateDTO createDTO) {
        Company company = companyRepository.findByEmail(companyEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Company not found with email: " + companyEmail));

        JobOffer jobOffer = modelMapper.map(createDTO, JobOffer.class);
        jobOffer.setCompany(company);

        JobOffer savedOffer = jobOfferRepository.save(jobOffer);

        JobOfferDetailDTO responseDTO = modelMapper.map(savedOffer, JobOfferDetailDTO.class);
        responseDTO.setCompanyName(company.getName());
        responseDTO.setCompanyDescription(company.getDescription());
        return responseDTO;
    }

    @Transactional(readOnly = true)
    public JobOfferDetailDTO getJobOfferById(Long id) {
        JobOffer jobOffer = jobOfferRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job Offer not found with ID: " + id));

        JobOfferDetailDTO responseDTO = modelMapper.map(jobOffer, JobOfferDetailDTO.class);
        responseDTO.setCompanyName(jobOffer.getCompany().getName());
        responseDTO.setCompanyDescription(jobOffer.getCompany().getDescription());
        return responseDTO;
    }
}
