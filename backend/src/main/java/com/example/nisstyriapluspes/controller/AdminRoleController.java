package com.example.nisstyriapluspes.controller;

import com.example.nisstyriapluspes.entity.Role;
import com.example.nisstyriapluspes.repository.RoleRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/roles")
public class AdminRoleController {

    private final RoleRepository roleRepository;

    public AdminRoleController(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @GetMapping
    public List<String> getRoles() {
        return roleRepository.findAll()
                .stream()
                .map(Role::getName)
                .sorted()
                .toList();
    }
}