package com.hospinfo.service;

import com.hospinfo.model.*;
import com.hospinfo.web.dto.*;
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {
    public UserDto toUserDto(UserAccount user) {
        return new UserDto(
                user.getId(),
                user.getFullName(),
                user.getContact(),
                user.getRole().name(),
                user.isEnabled()
        );
    }

    public PatientDto toPatientDto(PatientProfile profile) {
        UserAccount doctor = profile.getAttendingDoctor();
        return new PatientDto(
                profile.getId(),
                profile.getUser().getId(),
                profile.getUser().getFullName(),
                profile.getUser().getContact(),
                profile.getBirthDate(),
                profile.getAllergies(),
                doctor == null ? null : doctor.getFullName()
        );
    }

    public MedicalRecordDto toRecordDto(MedicalRecord record) {
        return new MedicalRecordDto(
                record.getId(),
                record.getAppointmentDate(),
                record.getComplaints(),
                record.getExamination(),
                record.getDiagnosisCode(),
                record.getTreatmentPlan(),
                record.getDoctor().getFullName(),
                record.getCreatedAt(),
                record.getUpdatedAt()
        );
    }

    public PrescriptionDto toPrescriptionDto(Prescription prescription, String warning) {
        return new PrescriptionDto(
                prescription.getId(),
                prescription.getMedicineOrProcedure(),
                prescription.getDosage(),
                prescription.getPeriodStart(),
                prescription.getPeriodEnd(),
                prescription.getStatus().name(),
                prescription.getDoctor().getFullName(),
                warning,
                prescription.getCreatedAt(),
                prescription.getUpdatedAt()
        );
    }

    public AuditLogDto toAuditDto(AuditLog log) {
        UserAccount actor = log.getActor();
        return new AuditLogDto(
                log.getId(),
                actor == null ? "system" : actor.getFullName(),
                actor == null ? "SYSTEM" : actor.getRole().name(),
                log.getAction(),
                log.getObjectType(),
                log.getObjectId(),
                log.getDetails(),
                log.getCreatedAt()
        );
    }
}