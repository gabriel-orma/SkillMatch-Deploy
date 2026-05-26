package com.example.skillmatchproject.dtos;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class JobOfferCreateDTO {

    @NotBlank
    private String title;

    @NotBlank
    private String description;

    @Positive
    private Double salary;

    private String requirements; // optional

    @NotNull
    @Min(1)
    private Integer vacancies;

    @NotNull
    @Future
    private LocalDateTime assessmentDate;
}
