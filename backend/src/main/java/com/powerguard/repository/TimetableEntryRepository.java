package com.powerguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.powerguard.entity.TimetableEntry;

public interface TimetableEntryRepository
        extends JpaRepository<TimetableEntry, Long> {

    List<TimetableEntry> findByLabIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(
            Long labId
    );

    List<TimetableEntry> findByLabIdAndDayOfWeekAndActiveTrue(
            Long labId, String dayOfWeek
    );
}