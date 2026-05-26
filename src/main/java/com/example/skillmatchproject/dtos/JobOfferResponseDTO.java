package com.example.skillmatchproject.dtos;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class JobOfferResponseDTO {
    private Long id;
    private String title;
    private Double salary;
    private Integer vacancies;
    private LocalDateTime assessmentDate;
    private String companyName;
}
