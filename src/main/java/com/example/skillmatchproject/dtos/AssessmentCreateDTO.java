package com.example.skillmatchproject.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AssessmentCreateDTO {

    @NotBlank
    private String title;

    @NotBlank
    private String type; // CODING, SQL, LOGIC

    @NotBlank
    private String visibility; // PUBLIC, PRIVATE

    // Required: every assessment is bound to a job offer in this domain model,
    // because eligibility to attempt depends on having applied to that offer.
    @NotNull
    private Long jobOfferId;
}
