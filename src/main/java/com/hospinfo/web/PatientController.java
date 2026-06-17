package com.hospinfo.web;

import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import com.hospinfo.service.AuthService;
import com.hospinfo.service.ClinicalService;
import com.hospinfo.web.dto.PatientCardDto;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patient")
public class PatientController {
    private final AuthService authService;
    private final ClinicalService clinicalService;

    public PatientController(AuthService authService, ClinicalService clinicalService) {
        this.authService = authService;
        this.clinicalService = clinicalService;
    }

    @GetMapping("/card")
    public PatientCardDto ownCard(@RequestHeader(value = "Authorization", required = false) String authorization) {
        UserAccount patient = authService.requireRole(authorization, Role.PATIENT);
        return clinicalService.patientOwnCard(patient);
    }
}