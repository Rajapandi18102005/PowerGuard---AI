
package com.powerguard.controller;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.powerguard.service.TimetableUploadService;

@RestController
@RequestMapping("/api/v1/timetables")
public class TimetableUploadController {

    private final TimetableUploadService timetableUploadService;

    public TimetableUploadController(
            TimetableUploadService timetableUploadService) {
        this.timetableUploadService = timetableUploadService;
    }

    @PostMapping(
            value = "/upload/{labId}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<Map<String, Object>> uploadTimetable(
            @PathVariable Long labId,
            @RequestParam("file") MultipartFile file) {

        Map<String, Object> response =
                timetableUploadService.uploadTimetable(labId, file);

        return ResponseEntity.ok(response);
    }
}
