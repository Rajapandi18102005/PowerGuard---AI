package com.powerguard.controller;

import com.powerguard.dto.ManualReadingRequest;
import com.powerguard.dto.ReadingResponse;
import com.powerguard.service.ReadingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/readings")
public class ReadingController {
    private final ReadingService readingService;
    public ReadingController(ReadingService readingService) { this.readingService = readingService; }
    @PostMapping("/manual")
    public ReadingResponse addManual(@Valid @RequestBody ManualReadingRequest request) {
        return readingService.recordManual(request);
    }
    @GetMapping
    public List<ReadingResponse> recent(@RequestParam String labCode) {
        return readingService.recent(labCode);
    }
}
