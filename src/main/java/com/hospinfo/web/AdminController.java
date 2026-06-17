package com.hospinfo.web;

import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import com.hospinfo.service.AdminService;
import com.hospinfo.service.AuthService;
import com.hospinfo.web.dto.CreateDoctorRequest;
import com.hospinfo.web.dto.UserDto;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AuthService authService;
    private final AdminService adminService;

    public AdminController(AuthService authService, AdminService adminService) {
        this.authService = authService;
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public List<UserDto> users(@RequestHeader(value = "Authorization", required = false) String authorization) {
        authService.requireRole(authorization, Role.ADMIN);
        return adminService.allUsers();
    }

    @PostMapping("/doctors")
    public UserDto createDoctor(@RequestHeader(value = "Authorization", required = false) String authorization,
                                @Valid @RequestBody CreateDoctorRequest request) {
        UserAccount admin = authService.requireRole(authorization, Role.ADMIN);
        return adminService.createDoctor(admin, request);
    }

    @PatchMapping("/users/{id}/enabled")
    public UserDto setEnabled(@RequestHeader(value = "Authorization", required = false) String authorization,
                              @PathVariable Long id,
                              @RequestParam boolean value) {
        UserAccount admin = authService.requireRole(authorization, Role.ADMIN);
        return adminService.setEnabled(admin, id, value);
    }
}