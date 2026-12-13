package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.ExaminationType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExaminationTypeRepository extends JpaRepository<ExaminationType, Long> {
    Optional<ExaminationType> findByCodeIgnoreCase(String code);
    List<ExaminationType> findAllByOrderByCategoryAscNameAsc();
}
