CREATE TABLE labs (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lab_code VARCHAR(30) NOT NULL UNIQUE,
    lab_name VARCHAR(100) NOT NULL,
    meter_code VARCHAR(30) NOT NULL UNIQUE,
    expected_power_w DOUBLE NOT NULL,
    operating_start TIME NOT NULL,
    operating_end TIME NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE readings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    lab_id BIGINT NOT NULL,
    source VARCHAR(20) NOT NULL,
    power_w DOUBLE NOT NULL,
    energy_kwh DOUBLE NULL,
    recorded_at DATETIME NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_readings_lab FOREIGN KEY (lab_id) REFERENCES labs(id),
    INDEX idx_readings_lab_time (lab_id, recorded_at)
);
