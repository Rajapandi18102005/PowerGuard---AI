package com.powerguard.controller;

import com.powerguard.dto.LabResponse;
import com.powerguard.repository.LabRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api/v1/labs")
public class LabController {
    private final LabRepository labRepository;
    public LabController(LabRepository labRepository) { this.labRepository = labRepository; }
    @GetMapping
    public List<LabResponse> getLabs() {
        return labRepository.findAll().stream().map(LabResponse::from).toList();
    }
}
