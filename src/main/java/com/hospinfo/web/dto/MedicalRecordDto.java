package com.hospinfo.web.dto;

import java.time.Instant;
import java.time.LocalDate;

public record MedicalRecordDto(
        Long id,
        LocalDate appointmentDate,
        String complaints,
        String examination,
        String diagnosisCode,
        String treatmentPlan,
        String doctorName,
        Instant createdAt,
        Instant updatedAt
) {}