
CREATE TABLE alerts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lab_id BIGINT NOT NULL,
    reading_id BIGINT,
    alert_type VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    message VARCHAR(500) NOT NULL,
    detected_power_w DOUBLE NOT NULL,
    expected_power_w DOUBLE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT fk_alerts_lab
        FOREIGN KEY (lab_id) REFERENCES labs(id),

    CONSTRAINT fk_alerts_reading
        FOREIGN KEY (reading_id) REFERENCES readings(id)
);
