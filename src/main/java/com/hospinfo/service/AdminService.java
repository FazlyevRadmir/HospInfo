package com.hospinfo.service;

import com.hospinfo.exception.ApiException;
import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import com.hospinfo.repository.UserAccountRepository;
import com.hospinfo.web.dto.CreateDoctorRequest;
import com.hospinfo.web.dto.UserDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminService {
    private final UserAccountRepository userRepository;
    private final AuthService authService;
    private final AuditService auditService;
    private final DtoMapper mapper;

    public AdminService(UserAccountRepository userRepository, AuthService authService, AuditService auditService, DtoMapper mapper) {
        this.userRepository = userRepository;
        this.authService = authService;
        this.auditService = auditService;
        this.mapper = mapper;
    }

    @Transactional
    public UserDto createDoctor(UserAccount admin, CreateDoctorRequest request) {
        String contact = request.contact().trim().toLowerCase();
        if (userRepository.existsByContactIgnoreCase(contact)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Пользователь с таким email/телефоном уже существует");
        }
        UserAccount doctor = new UserAccount();
        doctor.setFullName(request.fullName().trim());
        doctor.setContact(contact);
        doctor.setPasswordHash(authService.passwordEncoder().encode(request.password()));
        doctor.setRole(Role.DOCTOR);
        doctor.setEnabled(true);
        userRepository.save(doctor);
        auditService.write(admin, "DOCTOR_CREATED", "USER", doctor.getId(), "Администратор создал учётную запись врача");
        return mapper.toUserDto(doctor);
    }

    @Transactional(readOnly = true)
    public List<UserDto> allUsers() {
        return userRepository.findAll().stream().map(mapper::toUserDto).toList();
    }

    @Transactional
    public UserDto setEnabled(UserAccount admin, Long userId, boolean enabled) {
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Пользователь не найден"));
        if (user.getRole() == Role.ADMIN && !enabled) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Нельзя заблокировать администратора через интерфейс MVP");
        }
        user.setEnabled(enabled);
        userRepository.save(user);
        auditService.write(admin, enabled ? "USER_ENABLED" : "USER_DISABLED", "USER", user.getId(), "Изменён статус учётной записи");
        return mapper.toUserDto(user);
    }
}