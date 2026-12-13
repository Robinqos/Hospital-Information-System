package com.example.nisstyriapluspes.repository;

import com.example.nisstyriapluspes.entity.AtcGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AtcGroupRepository extends JpaRepository<AtcGroup, String> {
    List<AtcGroup> findByParentCodeOrderByCodeAsc(String parentCode);
    List<AtcGroup> findByLevelOrderByCodeAsc(Short level);
}


