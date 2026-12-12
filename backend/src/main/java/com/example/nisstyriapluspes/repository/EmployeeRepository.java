package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.Employee;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    @EntityGraph(attributePaths = {"person", "clinic"})
    Optional<Employee> findByPersonId(Long personId);

    @Override
    @EntityGraph(attributePaths = {"person", "clinic"})
    Optional<Employee> findById(Long id);

    @EntityGraph(attributePaths = {"person", "clinic"})
    @Query("SELECT e FROM Employee e JOIN e.person p ORDER BY p.lastName ASC, p.firstName ASC")
    List<Employee> findAllOrderedByName();
}
