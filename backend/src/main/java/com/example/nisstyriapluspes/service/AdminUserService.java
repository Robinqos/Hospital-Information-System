package com.example.nisstyriapluspes.service;

import com.example.nisstyriapluspes.dto.admin.AdminUserResponse;
import com.example.nisstyriapluspes.dto.admin.CreateUserRequest;
import com.example.nisstyriapluspes.dto.admin.UpdateUserRequest;
import com.example.nisstyriapluspes.dto.admin.UpdateUserStatusRequest;
import com.example.nisstyriapluspes.dto.admin.ResetPasswordRequest;
import com.example.nisstyriapluspes.entity.AppUser;
import com.example.nisstyriapluspes.entity.Person;
import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.enums.AuditAction;
import com.example.nisstyriapluspes.repository.AppUserRepository;
import com.example.nisstyriapluspes.repository.PersonRepository;
import com.example.nisstyriapluspes.repository.RoleRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class AdminUserService {

    private final AppUserRepository appUserRepository;
    private final PersonRepository personRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminUserService(
            AppUserRepository appUserRepository,
            PersonRepository personRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.appUserRepository = appUserRepository;
        this.personRepository = personRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> getUsers(
            String search,
            String role,
            Boolean enabled,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), 100),
                Sort.by("username").ascending()
        );

        String searchValue = search == null ? "" : search.trim();
        String roleValue = role == null ? "" : role.trim();

        return appUserRepository
                .searchUsers(
                        searchValue,
                        roleValue,
                        enabled,
                        pageable
                )
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUser(Long id) {
        AppUser user = findUser(id);

        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse createUser(
            CreateUserRequest request,
            String adminUsername
    ) {
        AppUser admin = findAdmin(adminUsername);

        String username = request.username().trim();
        String personalNumber =
                normalizeOptional(request.personalNumber());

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

        if (personalNumber != null &&
                personRepository.existsByPersonalNumber(personalNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Personal number already exists"
            );
        }

        validatePassword(request.password());

        Role role = findRole(request.role());

        Person person = new Person();

        person.setFirstName(request.firstName().trim());
        person.setLastName(request.lastName().trim());
        person.setPersonalNumber(personalNumber);
        person.setBirthDate(request.birthDate());
        person.setEmail(request.email().trim());
        person.setPhone(normalizeOptional(request.phone()));
        person.setAddress(normalizeOptional(request.address()));

        person = personRepository.save(person);

        AppUser user = new AppUser();

        user.setPerson(person);
        user.setRole(role);
        user.setUsername(username);
        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );
        user.setEnabled(request.enabled());

        user = appUserRepository.save(user);

        auditService.logInTransaction(
                admin,
                user,
                AuditAction.ACCOUNT_CREATE,
                "User account created",
                "app_user",
                user.getId(),
                true
        );

        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse updateUser(
            Long id,
            UpdateUserRequest request,
            String adminUsername
    ) {
        AppUser admin = findAdmin(adminUsername);
        AppUser user = findUser(id);

        Person person = user.getPerson();

        String personalNumber =
                normalizeOptional(request.personalNumber());

        if (personalNumber != null &&
                personRepository.existsByPersonalNumberAndIdNot(
                        personalNumber,
                        person.getId()
                )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Personal number already exists"
            );
        }

        Role newRole = findRole(request.role());

        String oldRole = user.getRole().getName();

        boolean roleChanged =
                !oldRole.equals(newRole.getName());

        if (admin.getId().equals(user.getId()) && roleChanged) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Administrator cannot change own role"
            );
        }

        person.setFirstName(request.firstName().trim());
        person.setLastName(request.lastName().trim());
        person.setPersonalNumber(personalNumber);
        person.setBirthDate(request.birthDate());
        person.setEmail(request.email().trim());
        person.setPhone(normalizeOptional(request.phone()));
        person.setAddress(normalizeOptional(request.address()));

        user.setRole(newRole);

        personRepository.save(person);
        appUserRepository.save(user);

        auditService.logInTransaction(
                admin,
                user,
                AuditAction.ACCOUNT_UPDATE,
                "User account updated",
                "app_user",
                user.getId(),
                true
        );

        if (roleChanged) {
            auditService.logInTransaction(
                    admin,
                    user,
                    AuditAction.ROLE_CHANGE,
                    "Role changed from " + oldRole +
                            " to " + newRole.getName(),
                    "app_user",
                    user.getId(),
                    true
            );
        }

        return toResponse(user);
    }

    @Transactional
    public AdminUserResponse updateUserStatus(
            Long id,
            UpdateUserStatusRequest request,
            String adminUsername
    ) {
        AppUser admin = findAdmin(adminUsername);
        AppUser user = findUser(id);

        boolean enabled = request.enabled();

        if (admin.getId().equals(user.getId()) && !enabled) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Administrator cannot deactivate own account"
            );
        }

        if (user.isEnabled() == enabled) {
            return toResponse(user);
        }

        user.setEnabled(enabled);

        appUserRepository.save(user);

        AuditAction action = enabled
                ? AuditAction.ACCOUNT_ACTIVATE
                : AuditAction.ACCOUNT_DEACTIVATE;

        String description = enabled
                ? "User account activated"
                : "User account deactivated";

        auditService.logInTransaction(
                admin,
                user,
                action,
                description,
                "app_user",
                user.getId(),
                true
        );

        return toResponse(user);
    }

    @Transactional
    public void resetPassword(
            Long id,
            ResetPasswordRequest request,
            String adminUsername
    ) {
        AppUser admin = findAdmin(adminUsername);
        AppUser user = findUser(id);

        validatePassword(request.password());

        user.setPasswordHash(
                passwordEncoder.encode(request.password())
        );

        appUserRepository.save(user);

        auditService.logInTransaction(
                admin,
                user,
                AuditAction.PASSWORD_RESET,
                "User password reset",
                "app_user",
                user.getId(),
                true
        );
    }

    private AppUser findUser(Long id) {

        return appUserRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );
    }

    private AppUser findAdmin(String username) {

        AppUser admin = appUserRepository
                .findByUsername(username)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User not found"
                        )
                );

        if (!admin.isEnabled() ||
                !"ADMIN".equals(admin.getRole().getName())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access required"
            );
        }

        return admin;
    }

    private Role findRole(String roleName) {

        return roleRepository.findByName(roleName)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid role"
                        )
                );
    }

    private void validatePassword(String password) {

        if (password == null ||
                password.isBlank() ||
                password.length() < 8 ||
                password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid password"
            );
        }
    }

    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    private AdminUserResponse toResponse(AppUser user) {

        Person person = user.getPerson();

        return new AdminUserResponse(
                user.getId(),
                person.getId(),
                person.getFirstName(),
                person.getLastName(),
                person.getPersonalNumber(),
                person.getBirthDate(),
                person.getEmail(),
                person.getPhone(),
                person.getAddress(),
                user.getUsername(),
                user.getRole().getName(),
                user.isEnabled()
        );
    }
}