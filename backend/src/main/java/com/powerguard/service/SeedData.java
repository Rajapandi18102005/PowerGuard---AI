package com.powerguard.service;

import com.powerguard.entity.Lab;
import com.powerguard.repository.LabRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.LocalTime;

@Configuration
public class SeedData {
    @Bean
    CommandLineRunner seedLabs(LabRepository labs) {
        return args -> {
            if (!labs.existsByLabCode("LAB-01")) {
                labs.save(new Lab("LAB-01", "Computer Laboratory", "MTR-001", 800.0,
                        LocalTime.of(9, 0), LocalTime.of(17, 0)));
            }
            if (!labs.existsByLabCode("LAB-02")) {
                labs.save(new Lab("LAB-02", "Networking Laboratory", "MTR-002", 1000.0,
                        LocalTime.of(9, 0), LocalTime.of(17, 0)));
            }
        };
    }
}
