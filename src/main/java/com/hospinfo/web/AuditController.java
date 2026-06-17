package com.hospinfo.web;

import com.hospinfo.model.Role;
import com.hospinfo.repository.AuditLogRepository;
import com.hospinfo.service.AuthService;
import com.hospinfo.service.DtoMapper;
import com.hospinfo.web.dto.AuditLogDto;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuthService authService;
    private final AuditLogRepository auditLogRepository;
    private final DtoMapper mapper;

    public AuditController(AuthService authService,
                           AuditLogRepository auditLogRepository,
                           DtoMapper mapper) {
        this.authService = authService;
        this.auditLogRepository = auditLogRepository;
        this.mapper = mapper;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AuditLogDto> audit(
            @RequestHeader(value = "Authorization", required = false) String authorization
    ) {
        authService.requireRole(authorization, Role.ADMIN);

        return auditLogRepository.findTop100ByOrderByCreatedAtDesc()
                .stream()
                .map(mapper::toAuditDto)
                .toList();
    }
}