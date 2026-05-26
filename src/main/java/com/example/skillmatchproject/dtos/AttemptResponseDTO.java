package com.example.skillmatchproject.dtos;

import lombok.Data;
import java.time.LocalDate;

@Data
public class AttemptResponseDTO {
    private Long id;
    private String assessmentTitle;
    private LocalDate attemptDate;
    private String status;
}
