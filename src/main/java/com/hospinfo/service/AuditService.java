package com.hospinfo.service;

import com.hospinfo.model.AuditLog;
import com.hospinfo.model.UserAccount;
import com.hospinfo.repository.AuditLogRepository;
import com.hospinfo.web.dto.AuditLogDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditService {
    private static final Logger log = LoggerFactory.getLogger(AuditService.class);
    private final AuditLogRepository auditLogRepository;
    private final DtoMapper mapper;

    public AuditService(AuditLogRepository auditLogRepository, DtoMapper mapper) {
        this.auditLogRepository = auditLogRepository;
        this.mapper = mapper;
    }

    @Transactional
    public void write(UserAccount actor, String action, String objectType, Long objectId, String details) {
        AuditLog audit = new AuditLog();
        audit.setActor(actor);
        audit.setAction(action);
        audit.setObjectType(objectType);
        audit.setObjectId(objectId);
        audit.setDetails(details);
        auditLogRepository.save(audit);
        log.info("audit action={} objectType={} objectId={} actorId={} details={}",
                action,
                objectType,
                objectId,
                actor == null ? null : actor.getId(),
                details);
    }

    @Transactional(readOnly = true)
    public List<AuditLogDto> last100() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc()
                .stream()
                .map(mapper::toAuditDto)
                .toList();
    }
}