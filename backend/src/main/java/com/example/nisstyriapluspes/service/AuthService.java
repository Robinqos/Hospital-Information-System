package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.auth.LoginRequest;
import com.example.nisstyriapluspes.dto.auth.LoginResponse;
import com.example.nisstyriapluspes.dto.auth.UserResponse;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AppUserRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AppUserRepository appUserRepository;
    private final AuditService auditService;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AppUserRepository appUserRepository,
            AuditService auditService
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.appUserRepository = appUserRepository;
        this.auditService = auditService;
    }

    public LoginResponse login(LoginRequest request) {

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.username(),
                            request.password()
                    )
            );
        } catch (AuthenticationException exception) {

            logFailedLogin(request.username());

            throw exception;
        }

        AppUser user = appUserRepository
                .findByUsername(authentication.getName())
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        String role = user.getRole().getName();

        String token = jwtService.generateToken(
                user.getUsername(),
                role
        );

        auditService.log(
                user,
                user,
                AuditAction.LOGIN_SUCCESS,
                "Successful login",
                "app_user",
                user.getId(),
                true
        );

        return new LoginResponse(
                token,
                user.getUsername(),
                role
        );
    }

    private void logFailedLogin(String username) {

        AppUser targetUser = appUserRepository
                .findByUsername(username)
                .orElse(null);

        auditService.log(
                null,
                targetUser,
                AuditAction.LOGIN_FAILED,
                "Failed login attempt",
                "app_user",
                targetUser == null ? null : targetUser.getId(),
                false
        );
    }

    public UserResponse getCurrentUser(String username) {

        AppUser user = appUserRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getPerson().getFirstName(),
                user.getPerson().getLastName(),
                user.getRole().getName()
        );
    }

    public void logout(String username) {

        AppUser user = appUserRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found")
                );

        auditService.log(
                user,
                user,
                AuditAction.LOGOUT,
                "Successful logout",
                "app_user",
                user.getId(),
                true
        );
    }
}