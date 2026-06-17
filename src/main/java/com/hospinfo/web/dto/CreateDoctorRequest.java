package com.hospinfo.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDoctorRequest(
        @NotBlank String fullName,
        @NotBlank String contact,
        @NotBlank @Size(min = 6, message = "пароль должен быть не короче 6 символов") String password
) {}