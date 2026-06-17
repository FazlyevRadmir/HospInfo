package com.hospinfo.web.dto;

import java.time.Instant;
import java.time.LocalDate;

public record PrescriptionDto(
        Long id,
        String medicineOrProcedure,
        String dosage,
        LocalDate periodStart,
        LocalDate periodEnd,
        String status,
        String doctorName,
        String warning,
        Instant createdAt,
        Instant updatedAt
) {}