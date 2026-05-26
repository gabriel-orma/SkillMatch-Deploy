package com.example.skillmatchproject.dtos;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class JobOfferDetailDTO {
    private Long id;
    private String title;
    private String description;
    private Double salary;
    private String requirements;
    private Integer vacancies;
    private LocalDateTime assessmentDate;
    private String companyName;
    private String companyDescription;
}
