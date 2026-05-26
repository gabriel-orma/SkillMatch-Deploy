package com.example.skillmatchproject.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import java.util.List;

@Data
public class AttemptRequestDTO {

    @NotEmpty
    @Valid
    private List<AnswerRequestDTO> answers;
}
