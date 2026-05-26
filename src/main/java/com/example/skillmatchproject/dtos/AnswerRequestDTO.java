package com.example.skillmatchproject.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnswerRequestDTO {

    @NotNull
    private Long questionId;

    @NotBlank
    private String responseText;
}
