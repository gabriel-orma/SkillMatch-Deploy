package com.example.skillmatchproject.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class QuestionCreateDTO {
    @NotBlank
    private String statement;
}
