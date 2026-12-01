package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.AppUser;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = {"role", "person"})
    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

}