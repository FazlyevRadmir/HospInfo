package com.hospinfo.web.dto;

import java.util.List;

public record PatientCardDto(
        PatientDto patient,
        List<MedicalRecordDto> records,
        List<PrescriptionDto> prescriptions
) {}