package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.AuditLog;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(
            AppUser user,
            AppUser targetUser,
            AuditAction action,
            String description,
            String entityType,
            Long entityId,
            boolean success
    ) {
        AuditLog auditLog = new AuditLog(
                user,
                targetUser,
                action,
                description,
                entityType,
                entityId,
                success
        );

        auditLogRepository.save(auditLog);
    }

    @Transactional
    public void logInTransaction(
            AppUser user,
            AppUser targetUser,
            AuditAction action,
            String description,
            String entityType,
            Long entityId,
            boolean success
    ) {
        AuditLog auditLog = new AuditLog(
                user,
                targetUser,
                action,
                description,
                entityType,
                entityId,
                success
        );

        auditLogRepository.save(auditLog);
    }
}