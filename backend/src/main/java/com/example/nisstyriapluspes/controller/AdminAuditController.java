package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.audit.AuditLogResponse;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.service.AdminAuditService;

import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/audit")
public class AdminAuditController {

    private final AdminAuditService adminAuditService;

    public AdminAuditController(
            AdminAuditService adminAuditService
    ) {
        this.adminAuditService = adminAuditService;
    }

    @GetMapping
    public PagedModel<AuditLogResponse> getLogs(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) Boolean success,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return new PagedModel<>(
                adminAuditService.getLogs(
                        search,
                        action,
                        success,
                        page,
                        size
                )
        );
    }

    @GetMapping("/actions")
    public List<AuditAction> getActions() {
        return adminAuditService.getActions();
    }
}