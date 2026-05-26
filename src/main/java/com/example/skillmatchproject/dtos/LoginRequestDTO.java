package com.example.skillmatchproject.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequestDTO {

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String password;

    // Frontend must send "USER" or "COMPANY"
    @NotBlank
    private String accountType;
}
