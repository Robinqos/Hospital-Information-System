package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.auth.RegisterRequest;
import com.example.nisstyriapluspes.dto.auth.RegisterResponse;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.PersonRepository;
import com.example.nisstyriapluspes.repository.RoleRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class RegistrationService {

    private final PersonRepository personRepository;
    private final AppUserRepository appUserRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public RegistrationService(
            PersonRepository personRepository,
            AppUserRepository appUserRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.personRepository = personRepository;
        this.appUserRepository = appUserRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        String username = request.username().trim();

        if (username.length() < 3) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid username"
            );
        }

        if (appUserRepository.existsByUsername(username)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Username already exists"
            );
        }

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password is too long"
            );
        }

        Role role = roleRepository.findByName("PATIENT")
                .orElseThrow(() ->
                        new IllegalStateException("Patient role not found")
                );

        Person person = new Person();

        person.setFirstName(request.firstName().trim());
        person.setLastName(request.lastName().trim());
        person.setEmail(request.email().trim());

        person = personRepository.save(person);

        AppUser user = new AppUser();

        user.setPerson(person);
        user.setRole(role);
        user.setUsername(username);
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        user.setEnabled(true);

        user = appUserRepository.save(user);

        auditService.logInTransaction(
                user,
                user,
                AuditAction.REGISTER,
                "Patient account registered",
                "app_user",
                user.getId(),
                true
        );

        return new RegisterResponse(
                user.getId(),
                user.getUsername(),
                role.getName()
        );
    }
}