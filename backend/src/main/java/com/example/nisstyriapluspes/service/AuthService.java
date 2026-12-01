package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.auth.LoginRequest;
import com.example.nisstyriapluspes.dto.auth.LoginResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import com.example.nisstyriapluspes.dto.auth.UserResponse;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AppUserRepository appUserRepository;

    public AuthService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AppUserRepository appUserRepository) {

        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.appUserRepository = appUserRepository;
    }

    public LoginResponse login(LoginRequest request) {

        Authentication authentication =
                authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                                request.username(),
                                request.password()
                        )
                );

        String username = authentication.getName();

        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority()
                .substring(5);

        String token = jwtService.generateToken(username, role);

        return new LoginResponse(token, username, role);
    }

    public UserResponse getCurrentUser(String username) {

        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() ->
                        new UsernameNotFoundException("User not found"));

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getPerson().getFirstName(),
                user.getPerson().getLastName(),
                user.getRole().getName()
        );
    }
}