package com.hospinfo.web;

import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import com.hospinfo.service.AuthService;
import com.hospinfo.service.ClinicalService;
import com.hospinfo.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctor")
public class DoctorController {
    private final AuthService authService;
    private final ClinicalService clinicalService;

    public DoctorController(AuthService authService, ClinicalService clinicalService) {
        this.authService = authService;
        this.clinicalService = clinicalService;
    }

    @GetMapping("/patients")
    public List<PatientDto> myPatients(@RequestHeader(value = "Authorization", required = false) String authorization) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.myPatients(doctor);
    }

    @GetMapping("/patients/search")
    public List<PatientDto> searchPatients(@RequestHeader(value = "Authorization", required = false) String authorization,
                                           @RequestParam(defaultValue = "") String q) {
        authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.searchPatients(q);
    }

    @PostMapping("/patients/{patientId}/attach")
    public PatientDto attach(@RequestHeader(value = "Authorization", required = false) String authorization,
                             @PathVariable Long patientId) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.attachPatient(doctor, patientId);
    }

    @GetMapping("/patients/{patientId}/card")
    public PatientCardDto card(@RequestHeader(value = "Authorization", required = false) String authorization,
                               @PathVariable Long patientId) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.doctorPatientCard(doctor, patientId);
    }

    @PostMapping("/patients/{patientId}/records")
    public MedicalRecordDto createRecord(@RequestHeader(value = "Authorization", required = false) String authorization,
                                         @PathVariable Long patientId,
                                         @Valid @RequestBody CreateRecordRequest request) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.createRecord(doctor, patientId, request);
    }

    @PutMapping("/records/{recordId}")
    public MedicalRecordDto updateRecord(@RequestHeader(value = "Authorization", required = false) String authorization,
                                         @PathVariable Long recordId,
                                         @Valid @RequestBody CreateRecordRequest request) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.updateRecord(doctor, recordId, request);
    }

    @PostMapping("/patients/{patientId}/prescriptions")
    public PrescriptionDto createPrescription(@RequestHeader(value = "Authorization", required = false) String authorization,
                                              @PathVariable Long patientId,
                                              @Valid @RequestBody CreatePrescriptionRequest request) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.createPrescription(doctor, patientId, request);
    }

    @PutMapping("/prescriptions/{prescriptionId}")
    public PrescriptionDto updatePrescription(@RequestHeader(value = "Authorization", required = false) String authorization,
                                              @PathVariable Long prescriptionId,
                                              @Valid @RequestBody UpdatePrescriptionRequest request) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.updatePrescription(doctor, prescriptionId, request);
    }

    @PatchMapping("/prescriptions/{prescriptionId}/cancel")
    public PrescriptionDto cancelPrescription(@RequestHeader(value = "Authorization", required = false) String authorization,
                                              @PathVariable Long prescriptionId) {
        UserAccount doctor = authService.requireRole(authorization, Role.DOCTOR);
        return clinicalService.cancelPrescription(doctor, prescriptionId);
    }
}