
package com.powerguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.powerguard.entity.Alert;

public interface AlertRepository extends JpaRepository<Alert, Long> {

    List<Alert> findAllByOrderByCreatedAtDesc();

    List<Alert> findTop100ByLab_LabCodeOrderByCreatedAtDesc(
            String labCode
    );

    List<Alert> findByStatusOrderByCreatedAtDesc(
            String status
    );

    long countByStatus(String status);

    // Prevent repeated open alerts for the same anomaly type and lab
    boolean existsByLab_LabCodeAndStatusAndAlertType(
            String labCode,
            String status,
            String alertType
    );
}
