package com.hospinfo.web.dto;

import java.time.LocalDate;

public record PatientDto(
        Long id,
        Long userId,
        String fullName,
        String contact,
        LocalDate birthDate,
        String allergies,
        String doctorName
) {}