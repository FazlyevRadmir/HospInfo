package com.hospinfo.service;

import com.hospinfo.exception.ApiException;
import com.hospinfo.model.AuthToken;
import com.hospinfo.model.PatientProfile;
import com.hospinfo.model.Role;
import com.hospinfo.model.UserAccount;
import com.hospinfo.repository.AuthTokenRepository;
import com.hospinfo.repository.PatientProfileRepository;
import com.hospinfo.repository.UserAccountRepository;
import com.hospinfo.web.dto.AuthResponse;
import com.hospinfo.web.dto.LoginRequest;
import com.hospinfo.web.dto.RegisterPatientRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.UUID;

@Service
public class AuthService {
    private final UserAccountRepository userRepository;
    private final PatientProfileRepository patientRepository;
    private final AuthTokenRepository tokenRepository;
    private final AuditService auditService;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(UserAccountRepository userRepository,
                       PatientProfileRepository patientRepository,
                       AuthTokenRepository tokenRepository,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.tokenRepository = tokenRepository;
        this.auditService = auditService;
    }

    @Transactional
    public AuthResponse registerPatient(RegisterPatientRequest request) {
        String contact = normalize(request.contact());
        if (userRepository.existsByContactIgnoreCase(contact)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Пользователь с таким email/телефоном уже существует");
        }
        UserAccount user = new UserAccount();
        user.setFullName(request.fullName().trim());
        user.setContact(contact);
        user.setPasswordHash(encoder.encode(request.password()));
        user.setRole(Role.PATIENT);
        user.setEnabled(true);
        userRepository.save(user);

        PatientProfile profile = new PatientProfile();
        profile.setUser(user);
        profile.setBirthDate(request.birthDate());
        profile.setAllergies(clean(request.allergies()));
        patientRepository.save(profile);

        auditService.write(user, "PATIENT_REGISTERED", "PATIENT", profile.getId(), "Пациент зарегистрировался самостоятельно");
        return issueToken(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        UserAccount user = userRepository.findByContactIgnoreCase(normalize(request.contact()))
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль"));
        if (!encoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Неверный логин или пароль");
        }
        auditService.write(user, "LOGIN", "USER", user.getId(), "Вход в систему");
        return issueToken(user);
    }

    @Transactional
    public void logout(String header) {
        String token = extractToken(header);
        tokenRepository.deleteByToken(token);
    }

    @Transactional(readOnly = true)
    public UserAccount requireUser(String header) {
        String token = extractToken(header);
        return tokenRepository.findByToken(token)
                .map(AuthToken::getUser)
                .filter(UserAccount::isEnabled)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Необходим вход в систему"));
    }

    public UserAccount requireRole(String header, Role role) {
        UserAccount user = requireUser(header);
        if (user.getRole() != role) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Недостаточно прав");
        }
        return user;
    }

    public UserAccount requireAnyRole(String header, Role... roles) {
        UserAccount user = requireUser(header);
        for (Role role : roles) {
            if (user.getRole() == role) return user;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Недостаточно прав");
    }

    public AuthResponse toAuthResponse(UserAccount user, String token) {
        return new AuthResponse(user.getId(), user.getFullName(), user.getContact(), user.getRole().name(), token);
    }

    public PasswordEncoder passwordEncoder() {
        return encoder;
    }

    private AuthResponse issueToken(UserAccount user) {
        AuthToken authToken = new AuthToken();
        authToken.setToken(UUID.randomUUID().toString().replace("-", ""));
        authToken.setUser(user);
        tokenRepository.save(authToken);
        return toAuthResponse(user, authToken.getToken());
    }

    private String extractToken(String header) {
        if (!StringUtils.hasText(header) || !header.startsWith("Bearer ")) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Необходим вход в систему");
        }
        return header.substring("Bearer ".length()).trim();
    }

    private String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Заполните логин/email");
        }
        return value.trim().toLowerCase();
    }

    private String clean(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }
}