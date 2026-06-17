package com.hospinfo.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateRecordRequest(
        @NotNull LocalDate appointmentDate,
        @NotBlank String complaints,
        @NotBlank String examination,
        @NotBlank String diagnosisCode,
        @NotBlank String treatmentPlan
) {}