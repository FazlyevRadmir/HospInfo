package com.hospinfo.service;

import com.hospinfo.exception.ApiException;
import com.hospinfo.model.*;
import com.hospinfo.repository.MedicalRecordRepository;
import com.hospinfo.repository.PatientProfileRepository;
import com.hospinfo.repository.PrescriptionRepository;
import com.hospinfo.web.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class ClinicalService {
    private final PatientProfileRepository patientRepository;
    private final MedicalRecordRepository recordRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public ClinicalService(PatientProfileRepository patientRepository,
                           MedicalRecordRepository recordRepository,
                           PrescriptionRepository prescriptionRepository,
                           AuditService auditService,
                           DtoMapper mapper) {
        this.patientRepository = patientRepository;
        this.recordRepository = recordRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<PatientDto> myPatients(UserAccount doctor) {
        return patientRepository.findAttachedToDoctor(doctor.getId())
                .stream().map(mapper::toPatientDto).toList();
    }

    @Transactional(readOnly = true)
    public List<PatientDto> searchPatients(String query) {
        String q = StringUtils.hasText(query) ? query.trim() : "";
        return patientRepository.searchByPatientName(q)
                .stream().limit(20).map(mapper::toPatientDto).toList();
    }

    @Transactional
    public PatientDto attachPatient(UserAccount doctor, Long patientId) {
        PatientProfile patient = findPatient(patientId);
        patient.setAttendingDoctor(doctor);
        patientRepository.save(patient);
        auditService.write(doctor, "PATIENT_ATTACHED", "PATIENT", patient.getId(), "Пациент прикреплён к врачу");
        return mapper.toPatientDto(patient);
    }

    @Transactional(readOnly = true)
    public PatientCardDto doctorPatientCard(UserAccount doctor, Long patientId) {
        PatientProfile patient = findAttachedPatient(doctor, patientId);
        return card(patient);
    }

    @Transactional(readOnly = true)
    public PatientCardDto patientOwnCard(UserAccount patientUser) {
        PatientProfile patient = patientRepository.findByUserId(patientUser.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Профиль пациента не найден"));
        return card(patient);
    }

    @Transactional
    public MedicalRecordDto createRecord(UserAccount doctor, Long patientId, CreateRecordRequest request) {
        PatientProfile patient = findAttachedPatient(doctor, patientId);
        MedicalRecord record = new MedicalRecord();
        record.setPatient(patient);
        record.setDoctor(doctor);
        record.setAppointmentDate(request.appointmentDate());
        record.setComplaints(request.complaints().trim());
        record.setExamination(request.examination().trim());
        record.setDiagnosisCode(request.diagnosisCode().trim());
        record.setTreatmentPlan(request.treatmentPlan().trim());
        recordRepository.save(record);
        auditService.write(doctor, "MEDICAL_RECORD_CREATED", "MEDICAL_RECORD", record.getId(), "Создана запись истории болезни");
        return mapper.toRecordDto(record);
    }

    @Transactional
    public MedicalRecordDto updateRecord(UserAccount doctor, Long recordId, CreateRecordRequest request) {
        MedicalRecord record = recordRepository.findById(recordId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Запись истории болезни не найдена"));
        if (!record.getDoctor().getId().equals(doctor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Редактировать можно только записи, созданные этим врачом");
        }
        record.setAppointmentDate(request.appointmentDate());
        record.setComplaints(request.complaints().trim());
        record.setExamination(request.examination().trim());
        record.setDiagnosisCode(request.diagnosisCode().trim());
        record.setTreatmentPlan(request.treatmentPlan().trim());
        recordRepository.save(record);
        auditService.write(doctor, "MEDICAL_RECORD_UPDATED", "MEDICAL_RECORD", record.getId(), "Изменена запись истории болезни");
        return mapper.toRecordDto(record);
    }

    @Transactional
    public PrescriptionDto createPrescription(UserAccount doctor, Long patientId, CreatePrescriptionRequest request) {
        PatientProfile patient = findAttachedPatient(doctor, patientId);
        validatePeriod(request.periodStart(), request.periodEnd());
        Prescription prescription = new Prescription();
        prescription.setPatient(patient);
        prescription.setDoctor(doctor);
        prescription.setMedicineOrProcedure(request.medicineOrProcedure().trim());
        prescription.setDosage(request.dosage().trim());
        prescription.setPeriodStart(request.periodStart());
        prescription.setPeriodEnd(request.periodEnd());
        prescription.setStatus(PrescriptionStatus.ACTIVE);
        prescriptionRepository.save(prescription);
        String warning = allergyWarning(patient, prescription.getMedicineOrProcedure());
        auditService.write(doctor, "PRESCRIPTION_CREATED", "PRESCRIPTION", prescription.getId(),
                warning == null ? "Создано назначение" : "Создано назначение; предупреждение: " + warning);
        return mapper.toPrescriptionDto(prescription, warning);
    }

    @Transactional
    public PrescriptionDto updatePrescription(UserAccount doctor, Long prescriptionId, UpdatePrescriptionRequest request) {
        Prescription prescription = findPrescriptionForDoctor(doctor, prescriptionId);
        validatePeriod(request.periodStart(), request.periodEnd());
        prescription.setMedicineOrProcedure(request.medicineOrProcedure().trim());
        prescription.setDosage(request.dosage().trim());
        prescription.setPeriodStart(request.periodStart());
        prescription.setPeriodEnd(request.periodEnd());
        if (StringUtils.hasText(request.status())) {
            prescription.setStatus(PrescriptionStatus.valueOf(request.status().trim().toUpperCase()));
        }
        prescriptionRepository.save(prescription);
        String warning = allergyWarning(prescription.getPatient(), prescription.getMedicineOrProcedure());
        auditService.write(doctor, "PRESCRIPTION_UPDATED", "PRESCRIPTION", prescription.getId(), "Изменено назначение");
        return mapper.toPrescriptionDto(prescription, warning);
    }

    @Transactional
    public PrescriptionDto cancelPrescription(UserAccount doctor, Long prescriptionId) {
        Prescription prescription = findPrescriptionForDoctor(doctor, prescriptionId);
        prescription.setStatus(PrescriptionStatus.CANCELED);
        prescriptionRepository.save(prescription);
        auditService.write(doctor, "PRESCRIPTION_CANCELED", "PRESCRIPTION", prescription.getId(), "Назначение отменено");
        return mapper.toPrescriptionDto(prescription, null);
    }

    private PatientCardDto card(PatientProfile patient) {
        List<MedicalRecordDto> records = recordRepository.findByPatientIdOrderByAppointmentDateDescCreatedAtDesc(patient.getId())
                .stream().map(mapper::toRecordDto).toList();
        List<PrescriptionDto> prescriptions = prescriptionRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId())
                .stream().map(p -> mapper.toPrescriptionDto(p, allergyWarning(patient, p.getMedicineOrProcedure()))).toList();
        return new PatientCardDto(mapper.toPatientDto(patient), records, prescriptions);
    }

    private PatientProfile findPatient(Long patientId) {
        return patientRepository.findById(patientId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пациент не найден"));
    }

    private PatientProfile findAttachedPatient(UserAccount doctor, Long patientId) {
        PatientProfile patient = findPatient(patientId);
        if (patient.getAttendingDoctor() == null || !patient.getAttendingDoctor().getId().equals(doctor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Пациент не прикреплён к этому врачу");
        }
        return patient;
    }

    private Prescription findPrescriptionForDoctor(UserAccount doctor, Long prescriptionId) {
        Prescription prescription = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Назначение не найдено"));
        if (!prescription.getDoctor().getId().equals(doctor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Редактировать можно только свои назначения");
        }
        return prescription;
    }

    private void validatePeriod(java.time.LocalDate start, java.time.LocalDate end) {
        if (end.isBefore(start)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Дата окончания не может быть раньше даты начала");
        }
    }

    private String allergyWarning(PatientProfile patient, String medicine) {
        if (!StringUtils.hasText(patient.getAllergies()) || !StringUtils.hasText(medicine)) return null;
        String allergies = patient.getAllergies().toLowerCase();
        String med = medicine.toLowerCase();
        for (String item : allergies.split("[,;\\n]")) {
            String allergy = item.trim();
            if (!allergy.isEmpty() && med.contains(allergy)) {
                return "У пациента указана аллергия: " + allergy;
            }
        }
        return null;
    }
}