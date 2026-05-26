package com.example.skillmatchproject.dtos;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ApplicationResponseDTO {
    private Long id;
    private LocalDate applicationDate;
    private String status;
    private String jobOfferTitle;
    private String companyName;

    // Student snapshot (used by the company-side endpoint to list candidates)
    private String studentFirstName;
    private String studentLastName;
    private String studentEmail;
    private String studentGithubUser;
}
