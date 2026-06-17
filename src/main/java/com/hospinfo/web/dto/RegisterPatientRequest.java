package com.hospinfo.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record RegisterPatientRequest(
        @NotBlank String fullName,
        @NotNull LocalDate birthDate,
        @NotBlank String contact,
        @NotBlank @Size(min = 6, message = "пароль должен быть не короче 6 символов") String password,
        String allergies
) {}