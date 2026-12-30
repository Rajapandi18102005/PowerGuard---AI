package com.powerguard.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.powerguard.entity.VirtualPowerControl;

public interface VirtualPowerControlRepository
        extends JpaRepository<VirtualPowerControl, Long> {

    Optional<VirtualPowerControl> findByLab_LabCode(String labCode);
}