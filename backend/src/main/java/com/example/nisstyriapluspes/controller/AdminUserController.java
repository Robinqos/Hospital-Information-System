package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.admin.AdminUserResponse;
import com.example.nisstyriapluspes.dto.admin.CreateUserRequest;
import com.example.nisstyriapluspes.dto.admin.UpdateUserRequest;
import com.example.nisstyriapluspes.dto.admin.UpdateUserStatusRequest;
import com.example.nisstyriapluspes.dto.admin.ResetPasswordRequest;
import com.example.nisstyriapluspes.service.AdminUserService;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public PagedModel<AdminUserResponse> getUsers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String role,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Page<AdminUserResponse> users = adminUserService.getUsers(
                search,
                role,
                enabled,
                page,
                size
        );

        return new PagedModel<>(users);
    }

    @GetMapping("/{id}")
    public AdminUserResponse getUser(@PathVariable Long id) {

        return adminUserService.getUser(id);
    }

    @PostMapping
    public ResponseEntity<AdminUserResponse> createUser(
            @Valid @RequestBody CreateUserRequest request,
            Authentication authentication
    ) {
        AdminUserResponse response = adminUserService.createUser(
                request,
                authentication.getName()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PutMapping("/{id}")
    public AdminUserResponse updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest request,
            Authentication authentication
    ) {
        return adminUserService.updateUser(
                id,
                request,
                authentication.getName()
        );
    }

    @PatchMapping("/{id}/status")
    public AdminUserResponse updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserStatusRequest request,
            Authentication authentication
    ) {
        return adminUserService.updateUserStatus(
                id,
                request,
                authentication.getName()
        );
    }

    @PatchMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetPasswordRequest request,
            Authentication authentication
    ) {
        adminUserService.resetPassword(
                id,
                request,
                authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

}