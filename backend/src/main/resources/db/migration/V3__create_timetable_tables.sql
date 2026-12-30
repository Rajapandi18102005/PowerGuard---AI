CREATE TABLE timetable_uploads (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lab_id BIGINT NOT NULL,
    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size_bytes BIGINT NOT NULL,
    processing_status VARCHAR(30) NOT NULL DEFAULT 'UPLOADED',
    extracted_text LONGTEXT NULL,
    processing_message VARCHAR(1000) NULL,
    uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_timetable_uploads_lab
        FOREIGN KEY (lab_id) REFERENCES labs(id),

    INDEX idx_timetable_uploads_lab (lab_id),
    INDEX idx_timetable_uploads_status (processing_status)
);

CREATE TABLE timetable_entries (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lab_id BIGINT NOT NULL,
    upload_id BIGINT NULL,
    day_of_week VARCHAR(10) NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    subject VARCHAR(150) NOT NULL,
    faculty VARCHAR(120) NULL,
    room VARCHAR(100) NULL,
    verification_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_timetable_entries_lab
        FOREIGN KEY (lab_id) REFERENCES labs(id),

    CONSTRAINT fk_timetable_entries_upload
        FOREIGN KEY (upload_id) REFERENCES timetable_uploads(id)
        ON DELETE SET NULL,

    INDEX idx_timetable_entries_lab_day (lab_id, day_of_week),
    INDEX idx_timetable_entries_time (lab_id, start_time, end_time),
    INDEX idx_timetable_entries_upload (upload_id)
);
