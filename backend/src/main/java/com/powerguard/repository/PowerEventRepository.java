package com.powerguard.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.powerguard.entity.PowerEvent;

public interface PowerEventRepository
        extends JpaRepository<PowerEvent, Long> {

    List<PowerEvent> findTop100ByOrderByCreatedAtDesc();

    List<PowerEvent> findTop100ByLab_LabCodeOrderByCreatedAtDesc(
            String labCode);
}