package com.kintaiflow.repository;

import com.kintaiflow.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, Long> {
    Optional<AttendanceRecord> findByUserIdAndWorkDate(Long userId, LocalDate workDate);

    List<AttendanceRecord> findByUserIdAndWorkDateBetweenOrderByWorkDateAsc(
            Long userId, LocalDate startDate, LocalDate endDate);

    @EntityGraph(attributePaths = {"user", "user.department"})
    List<AttendanceRecord> findByWorkDateBetweenOrderByWorkDateAsc(LocalDate startDate, LocalDate endDate);

    @EntityGraph(attributePaths = {"user", "user.department"})
    List<AttendanceRecord> findByWorkDate(LocalDate workDate);
}
