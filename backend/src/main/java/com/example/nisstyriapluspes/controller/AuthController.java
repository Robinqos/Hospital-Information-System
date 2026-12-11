package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.dto.auth.LoginRequest;
import com.example.nisstyriapluspes.dto.auth.LoginResponse;
import com.example.nisstyriapluspes.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import com.example.nisstyriapluspes.dto.auth.UserResponse;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import com.example.nisstyriapluspes.dto.auth.RegisterRequest;
import com.example.nisstyriapluspes.dto.auth.RegisterResponse;
import com.example.nisstyriapluspes.service.RegistrationService;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final RegistrationService registrationService;

    public AuthController(
            AuthService authService,
            RegistrationService registrationService
    ) {
        this.authService = authService;
        this.registrationService = registrationService;
    }

    @PostMapping("/login")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest request) {

        try {
            return authService.login(request);
        } catch (BadCredentialsException |
                 AccountStatusException |
                 UsernameNotFoundException exception) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser(Authentication authentication) {
        return authService.getCurrentUser(authentication.getName());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {

        authService.logout(authentication.getName());

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        RegisterResponse response = registrationService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

}