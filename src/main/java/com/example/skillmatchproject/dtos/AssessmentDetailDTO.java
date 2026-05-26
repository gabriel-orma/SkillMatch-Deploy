package com.example.skillmatchproject.dtos;

import lombok.Data;
import java.util.List;

@Data
public class AssessmentDetailDTO {
    private Long id;
    private String title;
    private String type;
    private String visibility;
    private List<QuestionResponseDTO> questions;
}
