package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.AppUser;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AppUserRepository
        extends JpaRepository<AppUser, Long> {

    @EntityGraph(attributePaths = {"role", "person"})
    Optional<AppUser> findByUsername(String username);

    boolean existsByUsername(String username);

    @Override
    @EntityGraph(attributePaths = {"role", "person"})
    Optional<AppUser> findById(Long id);

    @EntityGraph(attributePaths = {"role", "person"})
    @Query("""
            SELECT u FROM AppUser u
            JOIN u.person p
            JOIN u.role r
            WHERE (
                :search = ''
                OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.firstName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(p.lastName) LIKE LOWER(CONCAT('%', :search, '%'))
                OR LOWER(CONCAT(p.firstName, ' ', p.lastName))
                    LIKE LOWER(CONCAT('%', :search, '%'))
            )
            AND (:role = '' OR r.name = :role)
            AND (:enabled IS NULL OR u.enabled = :enabled)
            """)
    Page<AppUser> searchUsers(
            @Param("search") String search,
            @Param("role") String role,
            @Param("enabled") Boolean enabled,
            Pageable pageable
    );
}