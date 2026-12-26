package com.kintaiflow.repository;

import com.kintaiflow.entity.WorkShift;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WorkShiftRepository extends JpaRepository<WorkShift, Long> {
    Optional<WorkShift> findByIsDefaultTrue();
    Optional<WorkShift> findByCode(String code);
}
