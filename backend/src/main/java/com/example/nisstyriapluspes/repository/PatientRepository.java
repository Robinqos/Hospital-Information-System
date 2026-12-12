package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Patient;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    @EntityGraph(attributePaths = {"person", "primaryDoctor", "primaryDoctor.person"})
    Optional<Patient> findByPersonId(Long personId);

    @Override
    @EntityGraph(attributePaths = {"person", "primaryDoctor", "primaryDoctor.person"})
    Optional<Patient> findById(Long id);
}
