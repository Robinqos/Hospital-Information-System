package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.audit.AuditLogResponse;
import com.example.nisstyriapluspes.entity.AuditLog;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AuditLogRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
public class AdminAuditService {

    private final AuditLogRepository auditLogRepository;

    public AdminAuditService(
            AuditLogRepository auditLogRepository
    ) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getLogs(
            String search,
            AuditAction action,
            Boolean success,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by(
                        Sort.Order.desc("createdAt"),
                        Sort.Order.desc("id")
                )
        );

        String searchValue = search == null
                ? ""
                : search.trim();

        return auditLogRepository.searchLogs(
                searchValue,
                action,
                success,
                pageable
        ).map(this::toResponse);
    }

    public List<AuditAction> getActions() {
        return Arrays.asList(AuditAction.values());
    }

    private AuditLogResponse toResponse(AuditLog log) {

        return new AuditLogResponse(
                log.getId(),

                log.getUser() == null
                        ? null
                        : log.getUser().getUsername(),

                log.getTargetUser() == null
                        ? null
                        : log.getTargetUser().getUsername(),

                log.getAction(),
                log.getDescription(),
                log.getEntityType(),
                log.getEntityId(),
                log.isSuccess(),
                log.getCreatedAt()
        );
    }
}