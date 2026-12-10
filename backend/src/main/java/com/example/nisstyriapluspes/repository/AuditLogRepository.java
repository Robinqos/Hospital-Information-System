package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

}