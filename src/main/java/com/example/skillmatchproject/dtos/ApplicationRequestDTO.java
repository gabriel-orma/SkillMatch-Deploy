package com.example.skillmatchproject.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ApplicationRequestDTO {
    @NotNull
    private Long jobOfferId;
}
