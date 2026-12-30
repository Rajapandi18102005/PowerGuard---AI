
package com.powerguard.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.powerguard.entity.Reading;

public interface ReadingRepository extends JpaRepository<Reading, Long> {

    List<Reading> findTop100ByLab_LabCodeOrderByRecordedAtDesc(
            String labCode
    );

    Optional<Reading> findTopByLab_LabCodeOrderByRecordedAtDesc(
            String labCode
    );

    List<Reading> findByRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
            LocalDateTime fromDateTime,
            LocalDateTime toDateTime
    );
}
