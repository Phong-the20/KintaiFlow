package com.kintaiflow.repository;

import com.kintaiflow.entity.LeaveOtRequest;
import com.kintaiflow.entity.enums.RequestStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveOtRequestRepository extends JpaRepository<LeaveOtRequest, Long> {
    @EntityGraph(attributePaths = {"user", "user.department"})
    List<LeaveOtRequest> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "user.department"})
    List<LeaveOtRequest> findByStatusOrderByCreatedAtAsc(RequestStatus status);

    @EntityGraph(attributePaths = {"user", "user.department"})
    List<LeaveOtRequest> findByStatusAndUserDepartmentIdOrderByCreatedAtAsc(RequestStatus status, Long departmentId);

    @EntityGraph(attributePaths = {"user", "user.department"})
    List<LeaveOtRequest> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"user", "user.department"})
    Optional<LeaveOtRequest> findById(Long id);

    @Query("""
            SELECT COUNT(r) > 0 FROM LeaveOtRequest r
            WHERE r.user.id = :userId
              AND r.status IN (:activeStatuses)
              AND r.startDate <= :endDate
              AND r.endDate >= :startDate
            """)
    boolean existsOverlappingRequest(
            @Param("userId") Long userId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("activeStatuses") List<RequestStatus> activeStatuses);
}
