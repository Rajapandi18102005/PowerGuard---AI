CREATE TABLE power_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lab_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    power_w DOUBLE NULL,
    threshold_w DOUBLE NULL,
    description VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT fk_power_events_lab
        FOREIGN KEY (lab_id) REFERENCES labs(id),

    INDEX idx_power_events_lab_time (lab_id, created_at),
    INDEX idx_power_events_created_at (created_at)
);
