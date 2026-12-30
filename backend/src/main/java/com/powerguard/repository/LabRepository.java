package com.powerguard.repository;

import com.powerguard.entity.Lab;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface LabRepository extends JpaRepository<Lab, Long> {
    Optional<Lab> findByLabCode(String labCode);
    boolean existsByLabCode(String labCode);
}
