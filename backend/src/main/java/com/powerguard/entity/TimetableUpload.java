
package com.powerguard.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "timetable_uploads")
public class TimetableUpload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lab_id", nullable = false)
    private Long labId;

    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "processing_status", nullable = false, length = 30)
    private String processingStatus = "UPLOADED";

    @Column(name = "extracted_text", columnDefinition = "LONGTEXT")
    private String extractedText;

    @Column(name = "processing_message", length = 1000)
    private String processingMessage;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt;

    protected TimetableUpload() {
    }

    public TimetableUpload(Long labId, String originalFilename,
                           String contentType, Long fileSizeBytes) {
        this.labId = labId;
        this.originalFilename = originalFilename;
        this.contentType = contentType;
        this.fileSizeBytes = fileSizeBytes;
        this.processingStatus = "UPLOADED";
        this.uploadedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getLabId() {
        return labId;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getContentType() {
        return contentType;
    }

    public Long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public String getProcessingStatus() {
        return processingStatus;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public String getProcessingMessage() {
        return processingMessage;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setProcessingStatus(String processingStatus) {
        this.processingStatus = processingStatus;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public void setProcessingMessage(String processingMessage) {
        this.processingMessage = processingMessage;
    }
}
