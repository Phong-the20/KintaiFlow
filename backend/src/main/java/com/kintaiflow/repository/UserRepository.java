package com.kintaiflow.repository;

import com.kintaiflow.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @EntityGraph(attributePaths = {"department", "shift"})
    Optional<User> findByEmail(String email);

    @EntityGraph(attributePaths = {"department", "shift"})
    Optional<User> findById(Long id);

    @EntityGraph(attributePaths = {"department", "shift"})
    List<User> findAllByOrderByEmployeeCodeAsc();

    boolean existsByEmail(String email);
    boolean existsByEmployeeCode(String employeeCode);
}
