package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.AuditLog;
import com.example.nisstyriapluspes.enums.AuditAction;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, Long> {

    @EntityGraph(attributePaths = {"user", "targetUser"})
    @Query("""
            SELECT a FROM AuditLog a
            LEFT JOIN a.user u
            LEFT JOIN a.targetUser t
            WHERE (
                :search = ''
                OR LOWER(u.username)
                    LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(t.username)
                    LIKE LOWER(CONCAT('%', :search, '%'))
            )
            AND (:action IS NULL OR a.action = :action)
            AND (:success IS NULL OR a.success = :success)
            """)
    Page<AuditLog> searchLogs(
            @Param("search") String search,
            @Param("action") AuditAction action,
            @Param("success") Boolean success,
            Pageable pageable
    );
}