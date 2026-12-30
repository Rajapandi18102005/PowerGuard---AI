CREATE TABLE virtual_power_controls (
    id BIGINT NOT NULL AUTO_INCREMENT,
    lab_id BIGINT NOT NULL,
    max_power_w DOUBLE NOT NULL,
    virtual_power_on BOOLEAN NOT NULL DEFAULT TRUE,
    cutoff_at DATETIME NULL,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),
    CONSTRAINT uk_virtual_power_lab UNIQUE (lab_id),
    CONSTRAINT fk_virtual_power_lab
        FOREIGN KEY (lab_id) REFERENCES labs(id)
);