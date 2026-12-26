package com.kintaiflow.repository;

import com.kintaiflow.entity.MonthlyClosing;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlyClosingRepository extends JpaRepository<MonthlyClosing, Long> {
    boolean existsByYearMonth(String yearMonth);
    Optional<MonthlyClosing> findByYearMonth(String yearMonth);

    @EntityGraph(attributePaths = {"closedBy"})
    List<MonthlyClosing> findAllByOrderByYearMonthDesc();
}
