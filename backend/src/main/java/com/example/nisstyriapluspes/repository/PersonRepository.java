package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PersonRepository
        extends JpaRepository<Person, Long> {

    boolean existsByPersonalNumber(String personalNumber);

    Optional<Person> findByPersonalNumber(String personalNumber);

    boolean existsByPersonalNumberAndIdNot(
            String personalNumber,
            Long id
    );
}