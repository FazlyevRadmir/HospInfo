package com.hospinfo.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreatePrescriptionRequest(
        @NotBlank String medicineOrProcedure,
        @NotBlank String dosage,
        @NotNull LocalDate periodStart,
        @NotNull LocalDate periodEnd
) {}