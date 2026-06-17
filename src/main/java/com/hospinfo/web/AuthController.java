package com.hospinfo.web;

import com.hospinfo.model.UserAccount;
import com.hospinfo.service.AuthService;
import com.hospinfo.web.dto.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register-patient")
    public AuthResponse registerPatient(@Valid @RequestBody RegisterPatientRequest request) {
        return authService.registerPatient(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    public MessageDto logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.logout(authorization);
        return new MessageDto("Вы вышли из системы");
    }

    @GetMapping("/me")
    public AuthResponse me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        UserAccount user = authService.requireUser(authorization);
        return authService.toAuthResponse(user, null);
    }
}